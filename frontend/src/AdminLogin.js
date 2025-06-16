import React, { useState, useEffect } from "react";
import { useNavigate, Link } from "react-router-dom";
import "./AdminLogin.css";

function AdminLogin() {
  const [itsNumber, setItsNumber] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  // Check if admin is already authenticated on component mount
  useEffect(() => {
    const adminToken = localStorage.getItem("adminToken");
    if (adminToken) {
      // Admin is already authenticated, redirect to admin dashboard
      navigate("/dashboard/admin", { replace: true });
    }
  }, [navigate]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError("");

    const sanitizedITS = itsNumber.trim();
    const sanitizedPassword = password.trim();

    // Basic validation
    if (!sanitizedITS || !sanitizedPassword) {
      setError("Please enter both ITS Number and Password.");
      setLoading(false);
      return;
    }

    try {
      const res = await fetch(`${apiUrl}/admin/login`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ 
          itsNumber: sanitizedITS, 
          password: sanitizedPassword 
        }),
      });

      const data = await res.json();

      if (data.success) {
        localStorage.setItem("adminToken", data.token);
        navigate("/dashboard/admin");
      } else {
        setError(data.message || "Admin login failed.");
      }
    } catch (err) {
      console.error("Admin login error:", err);
      setError("Admin login failed. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="admin-login-container">
      {/* Back to user login link */}
      <div className="back-to-user-login">
        <Link to="/" className="back-link">
          ← Back to User Login
        </Link>
      </div>

      <div className="admin-login-box">
        <div className="admin-logo-container">
          <img 
            src="./ashara_Mubaraka_Logo.jpg" 
            alt="Admin Portal Logo" 
            className="admin-logo"
          />
          <div className="admin-badge">ADMIN</div>
        </div>
        
        <h3 className="admin-login-title">Admin Portal</h3>
        <p className="admin-login-subtitle">Mira Road Jamaat - Administrative Access</p>
        
        <form onSubmit={handleSubmit}>
          <div className="admin-input-group">
            <label className="admin-input-label">ITS Number</label>
            <input
              type="text"
              placeholder="Enter Admin ITS Number"
              value={itsNumber}
              onChange={(e) => setItsNumber(e.target.value)}
              required
              autoComplete="username"
            />
          </div>
          
          <div className="admin-input-group">
            <label className="admin-input-label">Password</label>
            <input
              type="password"
              placeholder="Enter Admin Password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
            />
          </div>
          
          <div className="admin-button-group">
            <button 
              type="submit" 
              className="admin-btn-primary" 
              disabled={loading || !itsNumber.trim() || !password.trim()}
            >
              {loading ? "Authenticating..." : "Login to Admin Portal"}
            </button>
          </div>
          
          {loading && <div className="admin-spinner"></div>}
          {error && <p className="admin-error">{error}</p>}
          
          
        </form>
      </div>
    </div>
  );
}

export default AdminLogin;