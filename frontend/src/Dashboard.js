import React, { useEffect, useState, useCallback, useRef } from "react";
import { useNavigate } from "react-router-dom";
import YoutubeComponent from "./YoutubeComponent";
import { useSecurityProtection } from "./hooks/useSecurityProtection";
import logger from "./utils/logger";
import "./Dashboard.css";
import "plyr/dist/plyr.css";

function Dashboard() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [videoId, setVideoId] = useState("");
  const [activeEvent, setActiveEvent] = useState(null);
  const apiUrl = process.env.REACT_APP_API_BASE_URL;
  const hasFetchedEvent = useRef(false);

  // Use custom security protection hook
  useSecurityProtection();

  const fetchActiveEvent = useCallback(async () => {
    // Prevent double-fetch in React StrictMode
    if (hasFetchedEvent.current) return;
    hasFetchedEvent.current = true;

    const token = localStorage.getItem("token");
    try {
      const res = await fetch(`${apiUrl}/active-event`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json",
        },
      });

      const data = await res.json();

      if (data.success && data.event) {
        setActiveEvent(data.event);
        setVideoId(data.event.videoId);
        logger.log("Active event fetched:", data.event);
      } else {
        setActiveEvent(null);
        setVideoId("");
        logger.log("No active event");
      }

    } catch (error) {
      logger.error("Error fetching active event:", error);
    }
  }, [apiUrl]);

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
          logger.error("Token validation failed:", data.message);
          localStorage.removeItem("token");
          navigate("/");
          return;
        }

        // Token is valid, proceed with loading
        logger.log("Token validation successful");
        setLoading(false);
        fetchActiveEvent();

      } catch (error) {
        logger.error("Token validation failed:", error);
        // On validation error, redirect to login
        localStorage.removeItem("token");
        navigate("/");
      }
    };

    validateToken();
  }, [navigate, apiUrl, fetchActiveEvent]);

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
      logger.error("Logout failed:", error);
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
            {activeEvent && activeEvent.logoBase64 && (
              <div className="logo-wrapper">
                <img
                  src={activeEvent.logoBase64}
                  alt="Logo"
                  className="logo-image"
                />
              </div>
            )}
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
          {/* Event Details */}
          {activeEvent && (
            <div className="event-info-card">
              <h2 className="event-info-title">
                {activeEvent.title}
              </h2>
              {activeEvent.description && (
                <p className="event-info-description">
                  {activeEvent.description}
                </p>
              )}
            </div>
          )}

          <div className="video-container">
            {videoId ? (
              <YoutubeComponent videoId={videoId} />
            ) : (
              <div style={{
                padding: '3rem 2rem',
                textAlign: 'center',
                background: 'rgba(0, 0, 0, 0.05)',
                borderRadius: '8px',
                color: '#666'
              }}>
                <p style={{ fontSize: '1.1rem', margin: 0 }}>
                  No live stream currently available.
                </p>
                <p style={{ fontSize: '0.9rem', marginTop: '0.5rem', color: '#999' }}>
                  Please check back later.
                </p>
              </div>
            )}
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
        <p>{process.env.REACT_APP_FOOTER_TEXT || "© 2026 Umoor Dakheliyah. All rights reserved."}</p>
      </footer>
    </div>
  );
}

export default Dashboard;
