# Customer Onboarding Guide - Jamaat Relay App
## Complete Deployment & Setup Process

---

## 📋 Pre-Onboarding Checklist

### Information to Collect from Customer:
- [ ] Jamaat Name (e.g., "Kandivali Jamaat")
- [ ] Primary Admin Contact Details
  - [ ] Name
  - [ ] ITS Number
  - [ ] Phone Number
  - [ ] Email Address
- [ ] Number of expected users
- [ ] YouTube Channel details (for live streaming)
- [ ] Custom domain preference (optional)
- [ ] Logo/Branding assets (if any)

---

## 🚀 Phase 1: Infrastructure Setup (Day 1)

### Step 1.1: Create Firebase Project
```bash
# 1. Go to https://console.firebase.google.com/
# 2. Click "Add project"
# 3. Enter project name: "kandivali-jamaat-relay"
# 4. Enable Google Analytics (optional)
# 5. Create project
```

### Step 1.2: Configure Firestore Database
```bash
# In Firebase Console:
# 1. Navigate to Firestore Database
# 2. Click "Create database"
# 3. Choose location: asia-south1 (Mumbai) or nearest
# 4. Start in Production mode
# 5. Click "Enable"
```

### Step 1.3: Set Firestore Security Rules
```javascript
// Go to Firestore > Rules tab
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Allow authenticated users to read their own data
    match /users/{userId} {
      allow read: if request.auth != null && request.auth.uid == userId;
      allow write: if false; // Only backend can write
    }
    
    // Allow authenticated users to read events
    match /events/{eventId} {
      allow read: if request.auth != null;
      allow write: if false; // Only backend can write
    }
    
    // Admin collection - no client access
    match /admins/{adminId} {
      allow read, write: if false; // Only backend
    }
    
    // Groups collection - read only for authenticated users
    match /groups/{groupId} {
      allow read: if request.auth != null;
      allow write: if false; // Only backend can write
    }
    
    // Jamaat settings - read only
    match /jamaat_settings/{settingId} {
      allow read: if true;
      allow write: if false; // Only backend can write
    }
    
    // Live streams - read only
    match /liveStreams/{streamId} {
      allow read: if true;
      allow write: if false; // Only backend can write
    }
  }
}






rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

### Step 1.4: Enable Firebase Authentication - NOT USED
```bash
# In Firebase Console:
# 1. Navigate to Authentication
# 2. Click "Get Started"
# 3. Enable "Email/Password" sign-in method
# 4. Save
```

### Step 1.5: Generate Firebase Service Account Key
```bash
# In Firebase Console:
# 1. Click Settings (⚙️) > Project settings
# 2. Go to "Service accounts" tab
# 3. Click "Generate new private key"
# 4. Click "Generate key"
# 5. Download the JSON file
# 6. Rename to: kandivali-firebase-credentials.json
# 7. Store securely (NEVER commit to git)
```

---

## 🖥️ Phase 2: Backend Deployment on Azure (Day 1-2)

### Step 2.1: Prepare Backend Configuration

**Update `application.properties`:**
```properties
# Server Configuration
server.port=8080
server.error.include-message=always

# Firebase Configuration
firebase.config.path=/home/appuser/firebase-credentials.json

# JWT Configuration (Generate new secret for each customer)
jwt.secret=KANDIVALI_SECURE_RANDOM_SECRET_KEY_MIN_256_BITS
jwt.expiration.ms=10800000

# CORS Configuration
cors.allowed.origins=https://kandivali-jamaat-relay.web.app,https://kandivali-jamaat.firebaseapp.com

# Rate Limiting
resilience4j.ratelimiter.instances.auth.limit-for-period=5
resilience4j.ratelimiter.instances.auth.limit-refresh-period=1m
resilience4j.ratelimiter.instances.auth.timeout-duration=0s

# Logging
logging.level.root=WARN
logging.level.its.relay.portal=INFO
logging.file.name=logs/jamaat-relay-app.log
```

**Generate JWT Secret:**
```bash
# Run this to generate a secure random secret
openssl rand -base64 64
# Copy the output to jwt.secret in application.properties
```

### Step 2.2: Build Backend JAR
```bash
cd backend

# Clean and build
mvn clean package -DskipTests

# Verify JAR is created
ls -lh target/*.jar
# Output: miraroad-jamaat-relay-portal-0.0.1-SNAPSHOT.jar
```

### Step 2.3: Create Azure Web App

**Using Azure Portal:**
```bash
# 1. Go to https://portal.azure.com/
# 2. Click "Create a resource"
# 3. Search for "Web App"
# 4. Click "Create"

# Configuration:
Subscription: [Your subscription]
Resource Group: rg-kandivali-jamaat
Name: kandivali-jamaat-backend
Publish: Code
Runtime stack: Java 17
Operating System: Linux
Region: Central India (or nearest)
App Service Plan: Create new (B1 or higher)

# 5. Click "Review + Create"
# 6. Click "Create"
```

**Using Azure CLI:**
```bash
# Login to Azure
az login

# Create resource group
az group create --name rg-kandivali-jamaat --location centralindia

# Create App Service Plan
az appservice plan create \
  --name asp-kandivali-jamaat \
  --resource-group rg-kandivali-jamaat \
  --sku B1 \
  --is-linux

# Create Web App
az webapp create \
  --resource-group rg-kandivali-jamaat \
  --plan asp-kandivali-jamaat \
  --name kandivali-jamaat-backend \
  --runtime "JAVA:17-java17"
```

### Step 2.4: Configure Azure Web App

**Application Settings (Environment Variables):**
```bash
# Using Azure Portal:
# 1. Go to Web App > Configuration > Application settings
# 2. Add the following settings:

FIREBASE_CONFIG_PATH=/home/site/wwwroot/firebase-credentials.json
JWT_SECRET_KEY=[Generated secret from Step 2.1]
CORS_ALLOWED_ORIGINS=https://kandivali-jamaat-relay.web.app,https://kandivali-jamaat.firebaseapp.com
WEBSITES_PORT=8080
JAVA_OPTS=-Xms512m -Xmx1024m

# 3. Click "Save"
```

**Using Azure CLI:**
```bash
az webapp config appsettings set \
  --resource-group rg-kandivali-jamaat \
  --name kandivali-jamaat-backend \
  --settings \
    FIREBASE_CONFIG_PATH="/home/site/wwwroot/firebase-credentials.json" \
    JWT_SECRET_KEY="[Your generated secret]" \
    CORS_ALLOWED_ORIGINS="https://kandivali-jamaat-relay.web.app" \
    WEBSITES_PORT=8080 \
    JAVA_OPTS="-Xms512m -Xmx1024m"
```

### Step 2.5: Upload Firebase Credentials to Azure

**Using Azure Portal:**
```bash
# 1. Go to Web App > Advanced Tools > Go (Kudu)
# 2. Click "Debug console" > CMD
# 3. Navigate to /home/site/wwwroot/
# 4. Drag and drop firebase-credentials.json
```

**Using Azure CLI:**
```bash
# Using FTPS
az webapp deployment list-publishing-credentials \
  --name kandivali-jamaat-backend \
  --resource-group rg-kandivali-jamaat

# Note the FTPS URL and credentials
# Use FileZilla or similar to upload firebase-credentials.json to /site/wwwroot/
```

**Using Azure App Service Extension (VS Code):**
```bash
# 1. Install "Azure App Service" extension in VS Code
# 2. Right-click Web App > Browse Files
# 3. Upload firebase-credentials.json to /site/wwwroot/
```

### Step 2.6: Deploy Backend JAR

**Using Azure CLI:**
```bash
# Deploy JAR file
az webapp deploy \
  --resource-group rg-kandivali-jamaat \
  --name kandivali-jamaat-backend \
  --src-path target/miraroad-jamaat-relay-portal-0.0.1-SNAPSHOT.jar \
  --type jar
```

**Using FTP:**
```bash
# Get deployment credentials
az webapp deployment list-publishing-credentials \
  --name kandivali-jamaat-backend \
  --resource-group rg-kandivali-jamaat

# Upload JAR to /site/wwwroot/app.jar using FTP client
```

### Step 2.7: Configure Startup Command

```bash
# Azure Portal:
# Web App > Configuration > General settings
# Startup Command:
java -jar /home/site/wwwroot/app.jar

# Save and restart
```

### Step 2.8: Verify Backend Deployment

```bash
# Check if backend is running
curl https://kandivali-jamaat-backend.azurewebsites.net/api/v1/health

# Check logs
az webapp log tail \
  --resource-group rg-kandivali-jamaat \
  --name kandivali-jamaat-backend
```

---

## 🌐 Phase 3: Frontend Deployment on Firebase (Day 2)

### Step 3.1: Update Frontend Configuration

**Update `.env.production`:**
```env
REACT_APP_API_BASE_URL=https://kandivali-jamaat-backend.azurewebsites.net/api/v1
REACT_APP_FOOTER_TEXT=© 2026 Kandivali Jamaat. All rights reserved.
```

**Update `firebase.json`:**
```json
{
  "hosting": {
    "public": "build",
    "ignore": [
      "firebase.json",
      "**/.*",
      "**/node_modules/**"
    ],
    "rewrites": [
      {
        "source": "**",
        "destination": "/index.html"
      }
    ],
    "headers": [
      {
        "source": "**/*.@(jpg|jpeg|gif|png|svg|webp)",
        "headers": [
          {
            "key": "Cache-Control",
            "value": "max-age=31536000"
          }
        ]
      },
      {
        "source": "**/*.@(js|css)",
        "headers": [
          {
            "key": "Cache-Control",
            "value": "max-age=31536000"
          }
        ]
      }
    ]
  }
}
```

**Update `.firebaserc`:**
```json
{
  "projects": {
    "default": "kandivali-jamaat-relay"
  }
}
```

### Step 3.2: Build Frontend

```bash
cd frontend

# Install dependencies
npm ci

# Build for production
npm run build

# Verify build
ls -lh build/
```

### Step 3.3: Deploy to Firebase Hosting

```bash
# Login to Firebase
firebase login

# Select project
firebase use kandivali-jamaat-relay

# Deploy
firebase deploy --only hosting

# Output will show:
# ✔ Deploy complete!
# Hosting URL: https://kandivali-jamaat-relay.web.app
```

### Step 3.4: Verify Frontend Deployment

```bash
# Open in browser
open https://kandivali-jamaat-relay.web.app

# Test user login page loads
# Test admin login page loads at /admin
```

---

## 🔧 Phase 4: Initial Data Setup (Day 2)

### Step 4.1: Create Default Group

**Run this in Firestore Console:**
```javascript
// Go to Firestore > Start collection

Collection ID: groups
Document ID: default_users

Fields:
{
  "name": "Default Users",
  "description": "All Kandivali Jamaat users",
  "isDefault": true,
  "createdAt": [Current timestamp],
  "createdBy": "SYSTEM",
  "memberCount": 0
}
```

### Step 4.2: Create First Admin User

**Hash admin password:**
```bash
# On your local machine or Azure Cloud Shell
cd backend

# Run password hash generator
mvn exec:java -Dexec.mainClass="its.relay.portal.util.PasswordHashGenerator" -Dexec.args="Admin@123"

# Copy the generated hash
```

**Create admin in Firestore:**
```javascript
// Firestore > admins collection

Document ID: [Admin ITS Number, e.g., 30416604]

Fields:
{
  "itsNumber": "30416604",
  "name": "Kandivali Admin",
  "password": "[Generated hash from above]",
  "role": "ADMIN",
  "createdAt": [Current timestamp],
  "active": true
}
```

### Step 4.3: Create Jamaat Settings

```javascript
// Firestore > jamaat_settings collection

Document ID: kandivali_jamaat

Fields:
{
  "jamaatId": "kandivali_jamaat",
  "name": "Kandivali Jamaat",
  "logoBase64": "",  // Will be uploaded via admin portal
  "createdAt": [Current timestamp],
  "updatedAt": [Current timestamp]
}
```

### Step 4.4: Initialize Live Streams Collection

```javascript
// Firestore > liveStreams collection

Document ID: current

Fields:
{
  "videoId": "",
  "updatedAt": [Current timestamp]
}
```

---

## 👥 Phase 5: User Data Import (Day 3)

### Step 5.1: Prepare User CSV

**Format:**
```csv
ITS,Name,Phone,Groups
30123456,Mohd Ali,9876543210,default_users
30234567,Ahmed Khan,9876543211,default_users
30345678,Fatima Sheikh,9876543212,default_users
```

### Step 5.2: Bulk Import Users

**Option A: Using Admin Portal (Recommended)**
```bash
# 1. Login to admin portal
https://kandivali-jamaat-relay.web.app/admin

# 2. Navigate to "Manage Users"
# 3. Click "Bulk Create"
# 4. Paste CSV data
# 5. Click "Create"
```

**Option B: Using API (For large datasets)**
```bash
# Get admin token first
curl -X POST https://kandivali-jamaat-backend.azurewebsites.net/api/v1/admin/login \
  -H "Content-Type: application/json" \
  -d '{"itsNumber":"30416604","password":"Admin@123"}'

# Save the token from response

# Bulk create users
curl -X POST https://kandivali-jamaat-backend.azurewebsites.net/api/v1/admin/users/bulk-create \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer [TOKEN]" \
  -d '{
    "bulkUserData": "ITS,Name,Phone,Groups\n30123456,Mohd Ali,9876543210,default_users"
  }'
```

---

## 🎨 Phase 6: Branding & Customization (Day 3)

### Step 6.1: Upload Jamaat Logo

```bash
# 1. Login to admin portal as admin
# 2. Navigate to "Settings"
# 3. Enter Jamaat Name: "Kandivali Jamaat"
# 4. Upload logo image (max 2MB, PNG/JPG)
# 5. Click "Save Settings"
```

### Step 6.2: Customize Footer (Already done in Phase 3)

Footer text is configured in `.env.production`:
```env
REACT_APP_FOOTER_TEXT=© 2026 Kandivali Jamaat. All rights reserved.
```

---

## 🎥 Phase 7: Event Setup (Day 3)

### Step 7.1: Create First Event

```bash
# 1. Login to admin portal
# 2. Navigate to "Manage Events"
# 3. Click "Create Event"
# 4. Fill in details:
   - Title: "Ashara Mubaraka 1448 Day 1"
   - Video ID: [YouTube Live Video ID]
   - Description: "Live from Kandivali Jamaat"
   - Status: Active
   - Groups: Select "Default Users" (or leave empty for all)
   - Upload event logo (optional)
# 5. Click "Create"
```

### Step 7.2: Get YouTube Video ID

```bash
# From YouTube Live URL:
# https://www.youtube.com/watch?v=qHlgIECysAQ
# Video ID is: qHlgIECysAQ

# Or from YouTube Live embed URL:
# https://www.youtube.com/embed/qHlgIECysAQ
# Video ID is: qHlgIECysAQ
```

---

## ✅ Phase 8: Testing & Validation (Day 3-4)

### Step 8.1: Backend Health Checks

```bash
# Test backend is running
curl https://kandivali-jamaat-backend.azurewebsites.net/api/v1/health

# Test admin login
curl -X POST https://kandivali-jamaat-backend.azurewebsites.net/api/v1/admin/login \
  -H "Content-Type: application/json" \
  -d '{"itsNumber":"30416604","password":"Admin@123"}'

# Should return: {"success":true,"token":"..."}
```

### Step 8.2: Frontend Checks

```bash
# User Portal:
✓ Open https://kandivali-jamaat-relay.web.app
✓ Logo displays correctly
✓ Footer shows correct text
✓ Login page loads
✓ Test login with a sample user
✓ Dashboard shows active event
✓ YouTube stream plays correctly

# Admin Portal:
✓ Open https://kandivali-jamaat-relay.web.app/admin
✓ Login with admin credentials
✓ Dashboard stats display correctly
✓ All management pages load (Users, Groups, Events, Settings)
✓ Create/Edit/Delete operations work
```

### Step 8.3: User Journey Testing

**Test User Login & Streaming:**
```bash
1. User visits: https://kandivali-jamaat-relay.web.app
2. Enter ITS Number
3. Click Login
4. Dashboard loads with event details
5. YouTube stream plays
6. Verify controls work (play/pause/volume)
7. Test logout
```

**Test Admin Operations:**
```bash
1. Admin visits: https://kandivali-jamaat-relay.web.app/admin
2. Enter admin ITS & password
3. Click Login
4. Verify dashboard stats
5. Create a test user
6. Create a test group
7. Create/Update event
8. Update settings
9. Test logout
```

---

## 📚 Phase 9: Documentation & Handover (Day 4)

### Step 9.1: Create Customer Documentation

**Create: `KANDIVALI_ADMIN_GUIDE.md`**
```markdown
# Kandivali Jamaat - Admin Portal Guide

## Access URLs
- User Portal: https://kandivali-jamaat-relay.web.app
- Admin Portal: https://kandivali-jamaat-relay.web.app/admin

## Admin Credentials
- ITS Number: [Provided separately]
- Password: [Provided separately]
- **IMPORTANT: Change password after first login**

## How to Stream Live Event

1. Login to Admin Portal
2. Go to "Manage Events"
3. Click "Create Event"
4. Enter event details:
   - Title: Event name
   - Video ID: YouTube video ID (from live stream URL)
   - Description: Event description
   - Status: Select "Active"
   - Groups: Leave empty for all users, or select specific groups
5. Click "Create"
6. Event will be live for all users immediately

## How to Manage Users

### Add Single User:
1. Go to "Manage Users"
2. Click "Create User"
3. Enter ITS Number, Name, Phone
4. Select groups (optional)
5. Click "Create"

### Bulk Add Users:
1. Go to "Manage Users"
2. Click "Bulk Create"
3. Paste CSV data in format: ITS,Name,Phone,Groups
4. Click "Create"

### Enable/Disable Users:
- Click "Enable" or "Disable" next to user name
- Or use "Enable All" / "Disable All" for bulk actions

## How to Manage Groups

1. Go to "Manage Groups"
2. Click "Create Group" to add new group
3. Enter group name and description
4. Use "Add All" to add all users to a group
5. Use "Remove All" to remove all users from a group

## Support Contact
- Email: [Your support email]
- Phone: [Your support phone]
```

### Step 9.2: Prepare Handover Checklist

**Create: `KANDIVALI_HANDOVER_CHECKLIST.md`**
```markdown
# Kandivali Jamaat - Handover Checklist

## ✅ Infrastructure
- [ ] Firebase project created and configured
- [ ] Firestore database initialized
- [ ] Firebase Hosting deployed
- [ ] Azure Web App created and deployed
- [ ] Azure App Service Plan configured
- [ ] Backend JAR deployed and running
- [ ] Firebase credentials uploaded to Azure
- [ ] Environment variables configured

## ✅ Application Setup
- [ ] Default group created
- [ ] Admin user created
- [ ] Jamaat settings configured
- [ ] Logo uploaded (if provided)
- [ ] Initial users imported
- [ ] Test event created and verified

## ✅ Testing
- [ ] Backend health check passed
- [ ] User login tested
- [ ] Admin login tested
- [ ] Event streaming tested
- [ ] User management tested
- [ ] Group management tested
- [ ] Event management tested

## ✅ Documentation
- [ ] Admin guide provided
- [ ] User guide provided (optional)
- [ ] Support contact shared
- [ ] Backup procedures documented

## ✅ Access Credentials Shared
- [ ] Admin ITS Number
- [ ] Admin Password (securely shared)
- [ ] Azure Portal access (if needed)
- [ ] Firebase Console access (if needed)

## 🔐 Security Notes
- All passwords shared via secure channel (not email)
- Customer advised to change admin password
- Firebase credentials stored securely
- JWT secret unique per customer
```

### Step 9.3: Create Backup Procedures

**Create: `KANDIVALI_BACKUP_GUIDE.md`**
```markdown
# Kandivali Jamaat - Backup & Disaster Recovery

## Firestore Backup

### Manual Backup:
1. Go to Firebase Console > Firestore
2. Click Export
3. Select collections to backup
4. Export to Cloud Storage bucket

### Automated Backup (Recommended):
```bash
# Using gcloud CLI
gcloud firestore export gs://kandivali-jamaat-backups/$(date +%Y%m%d)
```

## Backend JAR Backup:
- Keep copy of deployed JAR: `target/*.jar`
- Keep copy of `application.properties`
- Keep copy of Firebase credentials JSON

## Configuration Backup:
- Azure Web App settings (export from Portal)
- Firebase Hosting configuration
- Frontend `.env.production`

## Recovery Procedure:
1. Restore Firestore from backup
2. Redeploy backend JAR to Azure
3. Redeploy frontend to Firebase Hosting
4. Verify all services are running
```

---

## 💰 Phase 10: Billing & Ongoing Costs

### Step 10.1: Azure Costs (Monthly)

**Basic Setup (B1 App Service Plan):**
```
App Service Plan (B1): ₹1,200 - ₹1,500/month
- 1 Core CPU
- 1.75 GB RAM
- 10 GB Storage

Bandwidth: ₹100 - ₹300/month
- First 5GB free
- ₹5/GB after that

Total Azure: ~₹1,500 - ₹2,000/month
```

**Scaled Setup (S1 App Service Plan for more users):**
```
App Service Plan (S1): ₹3,500 - ₹4,500/month
- 1 Core CPU
- 1.75 GB RAM
- 50 GB Storage

Total Azure: ~₹4,000 - ₹5,000/month
```

### Step 10.2: Firebase Costs (Monthly)

**Spark Plan (Free):**
```
✓ 10GB Storage
✓ 50,000 reads/day
✓ 20,000 writes/day
✓ 10GB Hosting bandwidth/month

Good for: Small jamaats (<500 users, limited events)
```

**Blaze Plan (Pay-as-you-go):**
```
Storage: ₹0.15/GB/month
Read Operations: ₹0.04 per 100,000 reads
Write Operations: ₹0.10 per 100,000 writes
Hosting Bandwidth: ₹0.12/GB

Estimated for 1000 users: ₹500 - ₹1,000/month
```

### Step 10.3: Total Monthly Cost Estimate

**Small Jamaat (<500 users):**
```
Azure (B1): ₹1,500
Firebase (Spark - Free): ₹0
Total: ~₹1,500/month
```

**Medium Jamaat (500-2000 users):**
```
Azure (B1): ₹1,500
Firebase (Blaze): ₹800
Total: ~₹2,300/month
```

**Large Jamaat (2000+ users):**
```
Azure (S1): ₹4,000
Firebase (Blaze): ₹1,500
Total: ~₹5,500/month
```

---

## 📞 Phase 11: Support & Maintenance

### Step 11.1: Ongoing Support Tasks

**Daily:**
- Monitor backend logs for errors
- Check application health status
- Respond to customer issues

**Weekly:**
- Review Firebase usage and costs
- Review Azure App Service metrics
- Check for failed user logins
- Monitor event streaming quality

**Monthly:**
- Review and optimize costs
- Update dependencies if needed
- Backup Firestore database
- Review security logs

### Step 11.2: Customer Support Contact

**Provide customer with:**
```
Support Email: support@yourcompany.com
Support Phone: +91-XXXXX-XXXXX
Support Hours: 9 AM - 6 PM IST (Mon-Fri)
Emergency Contact: +91-XXXXX-XXXXX (24/7)

Response Times:
- Critical (App down): 1 hour
- High (Feature broken): 4 hours
- Medium (Minor issue): 24 hours
- Low (Enhancement): 7 days
```

---

## 🎯 Quick Reference - Complete Timeline

| Day | Phase | Tasks | Duration |
|-----|-------|-------|----------|
| **Day 1** | Infrastructure | Firebase setup, Azure setup | 4-6 hours |
| **Day 2** | Deployment | Backend deploy, Frontend deploy | 4-6 hours |
| **Day 2-3** | Data Setup | Admin creation, User import, Settings | 2-3 hours |
| **Day 3** | Configuration | Branding, Event setup | 1-2 hours |
| **Day 3-4** | Testing | Complete testing & validation | 3-4 hours |
| **Day 4** | Handover | Documentation, Training | 2-3 hours |

**Total Time: 3-4 days**

---

## 🚨 Common Issues & Troubleshooting

### Issue 1: Backend not responding
```bash
# Check Azure App Service logs
az webapp log tail --name kandivali-jamaat-backend --resource-group rg-kandivali-jamaat

# Common fixes:
- Verify JAVA_OPTS is set correctly
- Check Firebase credentials are uploaded
- Verify WEBSITES_PORT=8080
- Restart Web App
```

### Issue 2: CORS errors on frontend
```bash
# Update CORS_ALLOWED_ORIGINS in Azure App Settings
# Must include both:
- https://kandivali-jamaat-relay.web.app
- https://kandivali-jamaat-relay.firebaseapp.com
```

### Issue 3: Users can't login
```bash
# Check Firestore:
1. Verify user exists in /users collection
2. Check "enable" field is "Y"
3. Verify groups field is an array

# Check backend logs for authentication errors
```

### Issue 4: YouTube stream not playing
```bash
# Verify:
1. Video ID is correct (not full URL)
2. YouTube video is set to "Public" or "Unlisted"
3. Embedding is enabled on YouTube
4. Event status is "Active"
5. User has access to event (check groups)
```

---

## 📋 Post-Deployment Checklist

**Before Going Live:**
- [ ] All URLs tested and working
- [ ] Admin can login
- [ ] Test user can login
- [ ] Event streaming works
- [ ] All CRUD operations tested
- [ ] Mobile responsive tested
- [ ] HTTPS enabled (automatic on Firebase & Azure)
- [ ] Error pages display correctly
- [ ] Logo and branding correct
- [ ] Footer text correct
- [ ] Backup procedures in place
- [ ] Monitoring set up
- [ ] Customer trained on admin portal
- [ ] Support contact shared
- [ ] Credentials securely handed over

---

## 🎓 Training Session Agenda

**Duration: 1-2 hours**

### Session 1: Admin Portal Overview (30 mins)
- Login and dashboard
- Navigation overview
- Key metrics understanding

### Session 2: User Management (20 mins)
- Adding single user
- Bulk import users
- Enable/Disable users
- Viewing user details

### Session 3: Event Management (20 mins)
- Creating an event
- Getting YouTube video ID
- Activating/Deactivating events
- Managing event groups

### Session 4: Group Management (15 mins)
- Creating groups
- Adding users to groups
- Restricting events to groups

### Session 5: Settings & Branding (10 mins)
- Updating Jamaat name
- Uploading logo
- Verifying changes on user portal

### Session 6: Q&A (10 mins)
- Address customer questions
- Demonstrate common workflows
- Share support contact

---

## ✅ Success Criteria

**Customer onboarding is complete when:**
1. ✅ User portal is accessible and functional
2. ✅ Admin portal is accessible and functional
3. ✅ At least one admin user can login
4. ✅ At least 10 test users can login
5. ✅ At least one event is streaming successfully
6. ✅ Logo and branding are configured
7. ✅ Customer admin is trained
8. ✅ Documentation is provided
9. ✅ Support contact is shared
10. ✅ Backup procedures are in place

---

## 📞 Next Steps After Onboarding

1. **Monitor for 1 week** - Closely watch for any issues
2. **Collect feedback** - Ask customer about experience
3. **Optimize** - Adjust based on usage patterns
4. **Scale** - Upgrade resources if needed
5. **Maintain** - Regular updates and support

---

**Document Version:** 1.0
**Last Updated:** 2026-06-01
**Prepared For:** Kandivali Jamaat (Example Customer)
