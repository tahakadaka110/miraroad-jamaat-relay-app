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

        {/* Admin Controls Section 
        <section className="admin-controls-section">
          <h2 className="admin-controls-title">Admin Controls</h2>
          <div className="admin-controls-grid">
            <button onClick={handleManageUsers} className="admin-control-btn">
              Manage Users
            </button>
            <button onClick={handleManageStreams} className="admin-control-btn">
              Manage Streams
            </button>
            <button onClick={handleViewReports} className="admin-control-btn">
              View Reports
            </button>
            <button onClick={handleSystemSettings} className="admin-control-btn">
              System Settings
            </button>
            <button onClick={handleBroadcastMessage} className="admin-control-btn">
              Broadcast Message
            </button>
            <button onClick={handleBackupData} className="admin-control-btn">
              Backup Data
            </button>
          </div>
        </section>
        */}
      </main>
    </div>
  );
}

export default AdminDashboard;