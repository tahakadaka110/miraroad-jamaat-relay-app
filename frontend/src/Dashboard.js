import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import YoutubeComponent from "./YoutubeComponent";
import "./Dashboard.css";
import "plyr/dist/plyr.css";

function Dashboard() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/");
      return;
    }
    setLoading(false);
    // Disable right-click on the entire window
    const disableContextMenu = (e) => {
      e.preventDefault();
    };
    window.addEventListener("contextmenu", disableContextMenu);

    // Disable common developer tools shortcuts
    const disableShortcuts = (e) => {
      if (
          e.key === "F12" ||
          (e.ctrlKey && e.shiftKey && ["I", "J", "C"].includes(e.key.toUpperCase())) ||
          (e.ctrlKey && e.key.toLowerCase() === "u")
      ) {
        e.preventDefault();
        e.stopPropagation();
      }
    };
    window.addEventListener("keydown", disableShortcuts);

    // Cleanup on unmount
    return () => {
      window.removeEventListener("contextmenu", disableContextMenu);
      window.removeEventListener("keydown", disableShortcuts);
    };
  }, [navigate]);

  const handleLogout = async () => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/");
      return;
    }

    try {
      await fetch(`${apiUrl}/logout`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
      });

      localStorage.removeItem("token");
      navigate("/");
    } catch (error) {
      console.error("Logout failed:", error);
      alert("Logout failed. Try again.");
    }
  };

  if (loading) return <p className="loading">Loading...</p>;

  return (
    <div className="dashboard-container">
      {/* Header */}
      <header className="dashboard-header">
        <div className="header-content">
          <div className="logo-section">
            
            <h1 className="company-name">Mira Road Jamaat Relay Dashboard</h1>
          </div>
          <button className="logout-btn" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      {/* Main Content */}


      <div style={{position: "relative"}}>
        <YoutubeComponent/>
        {/* Transparent overlay to block right-click and interaction on iframe */}
        <div
            className="iframe-overlay"
            onContextMenu={(e) => e.preventDefault()}
        />
      </div>


      {/* Footer */}
      <footer className="dashboard-footer">
        <p>© 2025 Mira Road Jamaat Relay. All rights reserved.</p>
      </footer>
    </div>
  );
}

export default Dashboard;