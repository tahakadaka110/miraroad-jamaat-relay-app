import React, { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import "./AdminDashboard.css";

function AdminDashboard() {
  const [adminData, setAdminData] = useState(null);
  const [stats, setStats] = useState({
    totalUsers: 0,
    activeStreams: 0,
    todayLogins: 0,
    systemStatus: "Online"
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const [showCreateAdminForm, setShowCreateAdminForm] = useState(false);
  const [itsNumber, setItsNumber] = useState("");
  const [createAdminStatus, setCreateAdminStatus] = useState({
    loading: false,
    message: "",
    success: null
  });
  const [showCreateUserForm, setShowCreateUserForm] = useState(false);
  const [bulkItsNumbers, setBulkItsNumbers] = useState("");
  const [bulkCreateStatus, setBulkCreateStatus] = useState({
    loading: false,
    results: null,
    message: "",
    success: null,
  });
  const [activeTab, setActiveTab] = useState(null);
  const [bulkUserData, setBulkUserData] = useState("");
  const [showActiveForm, setShowActiveForm] = useState(false);
  const [statusMessage, setStatusMessage] = useState('');
  const [statusLoading, setStatusLoading] = useState(false);
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  // Check authentication and fetch admin data on component mount
  useEffect(() => {
    const adminToken = localStorage.getItem("adminToken");
    if (!adminToken) {
      navigate("/admin", { replace: true });
      return;
    }
    
    fetchAdminData();
    fetchDashboardStats();
  }, [navigate]);

  const fetchAdminData = async () => {
    try {
      const adminToken = localStorage.getItem("adminToken");
      const res = await fetch(`${apiUrl}/admin/profile`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${adminToken}`,
          "Content-Type": "application/json",
        },
      });

      const data = await res.json();
      
      if (data.success) {
        setAdminData(data.admin);
      } else {
        setError("Failed to fetch admin data");
        // If token is invalid, redirect to admin login
        if (res.status === 401) {
          handleLogout();
        }
      }
    } catch (err) {
      console.error("Error fetching admin data:", err);
      setError("Failed to load admin information");
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e) => {
    setBulkItsNumbers(e.target.value);
  };
  const fetchDashboardStats = async () => {
    try {
      const adminToken = localStorage.getItem("adminToken");
      const res = await fetch(`${apiUrl}/admin/dashboard-stats`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${adminToken}`,
          "Content-Type": "application/json",
        },
      });

      const data = await res.json();
      
      if (data.success) {
        setStats(data.stats);
      }
    } catch (err) {
      console.error("Error fetching dashboard stats:", err);
      // Don't show error for stats, just use default values
    }
  };

  const handleLogout = () => {
    localStorage.removeItem("adminToken");
    navigate("/admin", { replace: true });
  };

  const handleManageUsers = () => {
    // TODO: Navigate to user management page
    alert("User Management feature coming soon!");
  };

  const handleManageStreams = () => {
    // TODO: Navigate to stream management page
    alert("Stream Management feature coming soon!");
  };

  const handleViewReports = () => {
    // TODO: Navigate to reports page
    alert("Reports feature coming soon!");
  };

  const handleSystemSettings = () => {
    // TODO: Navigate to system settings page
    alert("System Settings feature coming soon!");
  };

  const handleBroadcastMessage = () => {
    // TODO: Open broadcast message modal
    alert("Broadcast Message feature coming soon!");
  };

  const handleBackupData = () => {
    // TODO: Implement data backup functionality
    alert("Data Backup feature coming soon!");
  };

  const handleCreateAdmin = () => {
    setShowCreateAdminForm(!showCreateAdminForm);
    setCreateAdminStatus({ loading: false, message: "", success: null });
    setItsNumber("");
    setShowActiveForm(false);
    setStatusMessage("");
    setItsNumber("");
    setShowCreateUserForm(false);
    setBulkCreateStatus({ loading: false, results: null, message: "", success: null });
    setBulkItsNumbers("");
  };

  const handleCreateAdminSubmit = async (e) => {
    e.preventDefault();
    setCreateAdminStatus({ loading: true, message: "", success: null });

    try {
      const adminToken = localStorage.getItem("adminToken");
      const res = await fetch(`${apiUrl}/admin/create-admin`, {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${adminToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ itsNumber })
      });

      const data = await res.json();

      if (data.success) {
        setCreateAdminStatus({
          loading: false,
          message: "Admin user created successfully!",
          success: true
        });
        setItsNumber(""); // Reset input
        setTimeout(() => setShowCreateAdminForm(false), 2000); // Hide form after 2 seconds
      } else {
        setCreateAdminStatus({
          loading: false,
          message: data.message || "Failed to create admin user",
          success: false
        });
      }
    } catch (err) {
      setCreateAdminStatus({
        loading: false,
        message: "Error connecting to server",
        success: false
      });
    }
  };

  const handleCreateUser = () => {
    setShowCreateUserForm((prev) => !prev);
    setBulkCreateStatus({ loading: false, results: null, message: "", success: null });
    setBulkItsNumbers("");
    setShowActiveForm(false);
    setStatusMessage("");
    setItsNumber("");
    setShowCreateAdminForm(false);
    setCreateAdminStatus({ loading: false, message: "", success: null });
    setItsNumber("");
  };

  const handleBulkCreateSubmit = async (e) => {
    e.preventDefault();
    setBulkCreateStatus({ loading: true, results: null, message: "", success: null });
    try {
      const adminToken = localStorage.getItem("adminToken");
      const res = await fetch(`${apiUrl}/admin/bulk-create`, {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${adminToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ bulkUserData }),
      });
      const data = await res.json();
      if (data.success) {
        setBulkCreateStatus({
          loading: false,
          results: data.results,
          message: "Bulk user creation completed.",
          success: true,
        });
        setBulkItsNumbers("");
      } else {
        setBulkCreateStatus({
          loading: false,
          results: null,
          message: data.message || "Bulk creation failed.",
          success: false,
        });
      }
    } catch (err) {
      setBulkCreateStatus({
        loading: false,
        results: null,
        message: "Error connecting to server.",
        success: false,
      });
    }
  };

  const handleActive = () => {
    setShowActiveForm(!showActiveForm);
    setShowCreateUserForm(false);
    setShowCreateAdminForm(false);
    setBulkCreateStatus({ loading: false, results: null, message: "", success: null });
    setBulkItsNumbers("");
    setCreateAdminStatus({ loading: false, message: "", success: null });
    setItsNumber("");

  };

  const handleCheckStatus = async () => {
    setStatusLoading(true);
    setStatusMessage('');
    try {
      const adminToken = localStorage.getItem("adminToken");
      const headers = {
        "Authorization": `Bearer ${adminToken}`,
        "Content-Type": "application/json",
      };

      const res = await fetch(`${apiUrl}/admin/user-status/${itsNumber}`, {
        method: "GET",
        headers,
      });
      const data = await res.json();
      if (data.active === 'Y') setStatusMessage('User is Active');
      else if (data.active === 'N') setStatusMessage('User is Inactive');
      else setStatusMessage('User not found');
    } catch (e) {
      setStatusMessage('Error fetching status');
    }
    setStatusLoading(false);
  };

  const handleResetStatus = async () => {
    setStatusLoading(true);
    setStatusMessage('');
    try {
      const adminToken = localStorage.getItem("adminToken");
      const headers = {

        "Authorization": `Bearer ${adminToken}`,
        "Content-Type": "application/json",
      };
      const res = await fetch(`${apiUrl}/admin/reset-status/${itsNumber}`, {
        method: "POST",
        headers,
      });
      const data = await res.json();
      setStatusMessage(data.success ? 'Status reset to Inactive' : 'Failed to reset status');
    } catch (e) {
      setStatusMessage('Error resetting status');
    }
    setStatusLoading(false);
  };

  const handleResetAll = async () => {
    if (!window.confirm('Are you sure you want to reset all users?')) return;
    setStatusLoading(true);
    setStatusMessage('');
    try {
      const adminToken = localStorage.getItem("adminToken");
      const headers = {

        "Authorization": `Bearer ${adminToken}`,
        "Content-Type": "application/json",
      };
      const res = await fetch(`${apiUrl}/admin/reset-all-status`, {
        method: "POST",
        headers,
      });
      const data = await res.json();
      setStatusMessage(data.success ? 'All statuses reset to Inactive' : 'Failed to reset all');
    } catch (e) {
      setStatusMessage('Error resetting all statuses');
    }
    setStatusLoading(false);
  };


  if (loading) {
    return (
      <div className="admin-dashboard-container">
        <div className="admin-loading">
          Loading Admin Dashboard...
        </div>
      </div>
    );
  }

  return (
    <div className="admin-dashboard-container">
      {/* Admin Header */}
      <header className="admin-dashboard-header">
        <div className="admin-header-content">
          <div className="admin-logo-section">
            
            <div>
              <h1 className="admin-company-name">
                Mira Road Jamaat
                <span className="admin-badge-header">Admin</span>
              </h1>
            </div>
          </div>
          
          <div style={{ display: 'flex', alignItems: 'center', gap: '1.5rem' }}>
            {adminData && (
              <div className="admin-welcome-info">
                <div className="admin-welcome-name">
                  Welcome, {adminData.name || `ITS ${adminData.itsNumber}`}
                </div>
                <div className="admin-welcome-id">
                  Admin ID: {adminData.itsNumber}
                </div>
              </div>
            )}
            <button 
              onClick={handleLogout}
              className="admin-logout-btn"
            >
              Logout
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="admin-dashboard-main">
        {error && (
            <div className="admin-error-message">
              {error}
            </div>
        )}

        {/* Stats Cards */}
        <section className="admin-stats-grid">
          <div className="admin-stat-card">
            <div className="admin-stat-number">{stats.totalUsers}</div>
            <div className="admin-stat-label">Total Users</div>
          </div>
          <div className="admin-stat-card">
            <div className="admin-stat-number">{stats.todayLogins}</div>
            <div className="admin-stat-label">Today's Logins</div>
          </div>
          <div className="admin-stat-card">
            <div className="admin-stat-number" style={{
              color: stats.systemStatus === 'Online' ? '#28a745' : '#dc3545'
            }}>
              {stats.systemStatus}
            </div>
            <div className="admin-stat-label">System Status</div>
          </div>
        </section>

        /* Admin Controls Section
        <section className="admin-controls-section">
          <h2 className="admin-controls-title">Admin Controls</h2>
          <div className="admin-controls-grid">
            <button onClick={handleActive} className="admin-control-btn">
              Reset User Status
            </button>
            <button onClick={handleCreateAdmin} className="admin-control-btn">
              Create Admin Users
            </button>
            <button onClick={handleCreateUser} className="admin-control-btn">
              Create Users
            </button>
            {/*<button onClick={handleManageStreams} className="admin-control-btn">
              Manage Streams
            </button>*/}
            {/*<button onClick={handleViewReports} className="admin-control-btn">
              View Reports
            </button>*/}
            {/*<button onClick={handleSystemSettings} className="admin-control-btn">
              System Settings
            </button>*/}
            {/*<button onClick={handleBroadcastMessage} className="admin-control-btn">
              Broadcast Message
            </button>*/}
            {/*<button onClick={handleBackupData} className="admin-control-btn">
              Backup Data
            </button>*/}
          </div>
        </section>

        {showCreateAdminForm && (
            <section className="admin-controls-section">
              <h2 className="admin-controls-title">Create Admin User</h2>
              <div className="centered-form-wrapper">
                <div className="admin-create-form-container">
                  <form onSubmit={handleCreateAdminSubmit} className="admin-create-form">
                    <div className="admin-form-row">{/*
                  <label htmlFor="itsNumber">ITS Number</label>*/}
                      <input
                          type="text"
                          id="itsNumber"
                          value={itsNumber}
                          onChange={(e) => setItsNumber(e.target.value)}
                          placeholder="Enter ITS Number"
                          required
                      />
                    </div>
                    <button
                        type="submit"
                        className="admin-control-btn"
                        disabled={createAdminStatus.loading}
                    >
                      {createAdminStatus.loading ? "Creating..." : "Save Admin User"}
                    </button>
                    {createAdminStatus.message && (
                        <div className={`admin-status-message ${createAdminStatus.success ? 'success' : 'error'}`}>
                          {createAdminStatus.message}
                        </div>
                    )}
                  </form>
                </div>
              </div>
            </section>
        )}
        {showCreateUserForm && (
            <section className="admin-controls-section">
          <h2 className="admin-controls-title">Create Users</h2>
            <div className="centered-form-wrapper">
              <div className="admin-create-form-container">
                <form onSubmit={handleBulkCreateSubmit} className="admin-create-form">
                  <div className="admin-form-row">
                    <label htmlFor="bulkUserData" style={{fontWeight: 600}}>
                      Bulk User Data: <span style={{color: "red"}}>*</span>
                    </label>
                    <textarea
                        id="bulkUserData"
                        className="styled-textarea"
                        value={bulkUserData}
                        onChange={e => setBulkUserData(e.target.value)}
                        rows={5}
                        placeholder={`e.g.\n52535253,firstname Lastname,7587686423\n53525352,firstname lastname,7609876543`}
                        required
                    />
                    <div style={{fontSize: "0.95rem", color: "#6c757d", marginTop: "0.25rem"}}>
                      Enter one user per line, in the format:
                      <code> ITSNumber,Name,PhoneNumber</code>
                    </div>
              </div>

              <button
                  type="submit"
                  className="admin-control-btn"
                  disabled={bulkCreateStatus.loading}
              >
                {bulkCreateStatus.loading ? "Creating..." : "Save Users"}
              </button>
              {bulkCreateStatus.message && (
                  <div className={`admin-status-message ${bulkCreateStatus.success ? "success" : "error"}`}>
                    {bulkCreateStatus.message}
                  </div>
              )}
              {bulkCreateStatus.results && (
                  <div className="admin-bulk-results">
                        <h4>Results:</h4>
                        <ul>
                          {Object.entries(bulkCreateStatus.results).map(([its, result]) => (
                              <li key={its}>
                                <strong>{its}:</strong> {result}
                              </li>
                          ))}
                        </ul>
                      </div>
                  )}
                </form>
              </div>
            </div>
            </section>
        )}
        {showActiveForm && (
            <section className="admin-controls-section">
              <h2 className="admin-controls-title">Reset Users</h2>
              <div className="centered-form-wrapper">
                <div className="admin-create-form-container">
                  <form
                      className="admin-active-status-form"
                      onSubmit={e => {
                        e.preventDefault();
                        // Default submit action: Check Status
                        handleCheckStatus();
                      }}
                  >
                    <div className="admin-form-row">
                      <label htmlFor="itsNumberInput" style={{ fontWeight: 600 }}>
                        ITS Number:
                      </label>
                      <input
                          id="itsNumberInput"
                          type="text"
                          value={itsNumber}
                          onChange={e => setItsNumber(e.target.value)}
                          placeholder="Enter ITS Number"
                      />
                    </div>

                    <div className="admin-form-row button-group">
                      <button
                          type="button"
                          onClick={handleCheckStatus}
                          disabled={!itsNumber || statusLoading}
                          className="admin-control-btn"
                      >
                        Check Status
                      </button>
                      <button
                          type="button"
                          onClick={handleResetStatus}
                          disabled={!itsNumber || statusLoading}
                          className="admin-control-btn"
                      >
                        Reset Status
                      </button>
                      <button
                          type="button"
                          onClick={handleResetAll}
                          disabled={statusLoading}
                          className="admin-control-btn"
                      >
                        Reset All
                      </button>
                    </div>

                    {statusMessage && (
                        <div className="admin-status-message" style={{ marginTop: "1rem" }}>
                          {statusMessage}
                        </div>
                    )}

                  </form>
                </div>
              </div>
            </section>
        )}

      </main>
    </div>
  );
}

export default AdminDashboard;