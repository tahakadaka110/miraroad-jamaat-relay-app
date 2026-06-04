import React, { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import DashboardStats from "./components/admin/DashboardStats";
import UserManagement from "./components/admin/UserManagement";
import GroupManagement from "./components/admin/GroupManagement";
import EventManagement from "./components/admin/EventManagement";
import AdminManagement from "./components/admin/AdminManagement";
import JamaatSettings from "./components/admin/JamaatSettings";
import RegistrationManagement from "./components/admin/RegistrationManagement";
import "./AdminDashboard.css";

function AdminDashboard() {
  const [activeSection, setActiveSection] = useState('dashboard');
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const apiUrl = process.env.REACT_APP_API_BASE_URL;
  const registrationEnabled = process.env.REACT_APP_REGISTRATION_ENABLED === 'true';

  useEffect(() => {
    const adminToken = localStorage.getItem("adminToken");
    if (!adminToken) {
      navigate("/admin", { replace: true });
      return;
    }
    setLoading(false);
  }, [navigate]);

  const getAuthHeaders = useCallback(() => ({
    'Authorization': `Bearer ${localStorage.getItem('adminToken')}`,
    'Content-Type': 'application/json'
  }), []);

  const handleLogout = () => {
    localStorage.removeItem("adminToken");
    navigate("/admin", { replace: true });
  };

  if (loading) {
    return <div className="admin-loading">Loading...</div>;
  }

  return (
    <div className="admin-dashboard-container">
      <header className="admin-dashboard-header">
        {/* First Row - Title and Logout */}
        <div className="admin-header-top">
          <div className="admin-logo-section">
            <div className="admin-title-section">
              <h1>
                Admin Dashboard <span className="admin-badge">ADMIN</span>
              </h1>
            </div>
          </div>
          <button onClick={handleLogout} className="admin-logout-btn">
            Logout
          </button>
        </div>

        {/* Second Row - Navigation */}
        <nav className="admin-nav">
          <button
            className={`admin-nav-btn ${activeSection === 'dashboard' ? 'active' : ''}`}
            onClick={() => setActiveSection('dashboard')}
          >
            Dashboard
          </button>
          <button
            className={`admin-nav-btn ${activeSection === 'users' ? 'active' : ''}`}
            onClick={() => setActiveSection('users')}
          >
            Mumineen
          </button>
          <button
            className={`admin-nav-btn ${activeSection === 'groups' ? 'active' : ''}`}
            onClick={() => setActiveSection('groups')}
          >
            Groups
          </button>
          <button
            className={`admin-nav-btn ${activeSection === 'events' ? 'active' : ''}`}
            onClick={() => setActiveSection('events')}
          >
            Events
          </button>
          <button
            className={`admin-nav-btn ${activeSection === 'admins' ? 'active' : ''}`}
            onClick={() => setActiveSection('admins')}
          >
            Admins
          </button>
          {registrationEnabled && (
            <button
              className={`admin-nav-btn ${activeSection === 'registration' ? 'active' : ''}`}
              onClick={() => setActiveSection('registration')}
            >
              Mumineen Registrations
            </button>
          )}
          <button
            className={`admin-nav-btn ${activeSection === 'settings' ? 'active' : ''}`}
            onClick={() => setActiveSection('settings')}
          >
            Settings
          </button>
        </nav>
      </header>

      <main className="admin-main-content">
        {activeSection === 'dashboard' && (
          <DashboardStats apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {activeSection === 'users' && (
          <UserManagement apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {activeSection === 'groups' && (
          <GroupManagement apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {activeSection === 'events' && (
          <EventManagement apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {activeSection === 'admins' && (
          <AdminManagement apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {registrationEnabled && activeSection === 'registration' && (
          <RegistrationManagement apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
        {activeSection === 'settings' && (
          <JamaatSettings apiUrl={apiUrl} getAuthHeaders={getAuthHeaders} />
        )}
      </main>

      <footer className="admin-footer">
        <p>{process.env.REACT_APP_FOOTER_TEXT || "© 2025 Umoor Dakheliyah. All rights reserved."}</p>
      </footer>
    </div>
  );
}

export default AdminDashboard;
