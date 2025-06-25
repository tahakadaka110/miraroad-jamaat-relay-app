import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import YoutubeComponent from "./YoutubeComponent";
import "./Dashboard.css";
import "plyr/dist/plyr.css";

function Dashboard() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [videoId, setVideoId] = useState("");
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/");
      return;
    }

    // Validate token with API
    const validateToken = async () => {
      try {
        const response = await fetch(`${apiUrl}/validate`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
        });

        const data = await response.json();

        if (!response.ok || !data.success) {
          // Token is invalid, redirect to login
          console.error("Token validation failed:", data.message);
          localStorage.removeItem("token");
          navigate("/");
          return;
        }

        // Token is valid, proceed with loading
        console.log("Token validation successful:", data.message);
        setLoading(false);
        fetchVideoId();
        
      } catch (error) {
        console.error("Token validation failed:", error);
        // On validation error, redirect to login
        localStorage.removeItem("token");
        navigate("/");
      }
    };

    validateToken();

    // Enhanced right-click protection
    const disableContextMenu = (e) => {
      e.preventDefault();
      e.stopPropagation();
      return false;
    };

    // Enhanced keyboard shortcuts protection
    const disableShortcuts = (e) => {
      // F12, Ctrl+Shift+I, Ctrl+Shift+J, Ctrl+Shift+C, Ctrl+U, Ctrl+S, Ctrl+A, Ctrl+P
      if (
        e.key === "F12" ||
        (e.ctrlKey && e.shiftKey && ["I", "J", "C", "K"].includes(e.key.toUpperCase())) ||
        (e.ctrlKey && ["U", "S", "A", "P", "F"].includes(e.key.toUpperCase())) ||
        (e.altKey && ["F4", "Tab"].includes(e.key)) ||
        e.key === "F5" ||
        (e.ctrlKey && e.key === "r") ||
        (e.ctrlKey && e.key === "R")
      ) {
        e.preventDefault();
        e.stopPropagation();
        return false;
      }
    };

    // Disable text selection
    const disableSelection = (e) => {
      if (e.ctrlKey && e.key === "a") {
        e.preventDefault();
        return false;
      }
    };

    // Disable drag and drop
    const disableDragDrop = (e) => {
      e.preventDefault();
      return false;
    };

    // Add event listeners
    document.addEventListener("contextmenu", disableContextMenu, true);
    document.addEventListener("keydown", disableShortcuts, true);
    document.addEventListener("keydown", disableSelection, true);
    document.addEventListener("selectstart", disableSelection, true);
    document.addEventListener("dragstart", disableDragDrop, true);
    document.addEventListener("drop", disableDragDrop, true);

    // Disable developer tools detection
    const devtools = {
      open: false,
      orientation: null
    };

    async function fetchVideoId() {
      const token = localStorage.getItem("token");
      const res = await fetch(`${apiUrl}/getStream`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json",
        },
      });


      const data = await res.json();
      setVideoId(data.videoId);

    }



    setInterval(() => {
      if (window.outerHeight - window.innerHeight > 160 || window.outerWidth - window.innerWidth > 160) {
        if (!devtools.open) {
          devtools.open = true;
          console.clear();
          console.log("Developer tools detected!");
        }
      } else {
        devtools.open = false;
      }
    }, 500);

    // Disable console
    if (typeof console !== "undefined") {
      console.log = console.warn = console.error = console.info = console.debug = console.trace = () => {};
    }

    // Cleanup on unmount
    return () => {
      document.removeEventListener("contextmenu", disableContextMenu, true);
      document.removeEventListener("keydown", disableShortcuts, true);
      document.removeEventListener("keydown", disableSelection, true);
      document.removeEventListener("selectstart", disableSelection, true);
      document.removeEventListener("dragstart", disableDragDrop, true);
      document.removeEventListener("drop", disableDragDrop, true);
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
            <div className="logo-wrapper">
              <img 
                src="./ashara_Mubaraka_Logo.jpg" 
                alt="Mira Road Jamaat Logo" 
                className="logo-image"
              />
              
            </div>
            <h1 className="company-name">Waaz Relay Dashboard</h1>
          </div>
          {/* Desktop logout button */}
          <button className="logout-btn" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main className="dashboard-main">
        <div className="video-section">
          <h2 className="video-title">Live Stream</h2>
          <div className="video-container">
            {videoId ? <YoutubeComponent videoId={videoId} /> : <p>Loading video...</p>}
            {/* Enhanced overlay for security */}
            <div
              className="iframe-overlay"
              onContextMenu={(e) => {
                e.preventDefault();
                e.stopPropagation();
                return false;
              }}
              onMouseDown={(e) => {
                if (e.button === 2) {
                  e.preventDefault();
                  return false;
                }
              }}
              onTouchStart={(e) => {
                if (e.touches.length > 1) {
                  e.preventDefault();
                  return false;
                }
              }}
              style={{
                position: 'absolute',
                top: 0,
                left: 0,
                width: '100%',
                height: '100%',
                zIndex: 1,
                pointerEvents: 'none',
                background: 'transparent'
              }}
            />
          </div>
        </div>
        
        {/* Mobile logout section - only visible on mobile */}
        <div className="mobile-logout-section">
          <button className="mobile-logout-btn" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </main>

      {/* Footer */}
      <footer className="dashboard-footer">
        <p>© 2025 Mira Road Jamaat , Umoor Dakheliyah. All rights reserved.</p>
      </footer>
    </div>
  );
}

export default Dashboard;