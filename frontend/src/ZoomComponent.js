import React, { useEffect, useRef, useState, useCallback } from "react";
import ZoomMtgEmbedded from "@zoom/meetingsdk/embedded";
import "./ZoomComponent.css";

function ZoomComponent() {
  const zoomClientRef = useRef(null);
  const initializedRef = useRef(false);
  const joinedRef = useRef(false);
  const [dimensions, setDimensions] = useState({ width: 1000, height: 600 });
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState(null);
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  // Debug logging
  console.log("ZoomComponent render - apiUrl:", apiUrl);
  console.log("ZoomComponent render - isLoading:", isLoading);
  console.log("ZoomComponent render - error:", error);





  // Function to update Zoom video dimensions
  const updateZoomDimensions = useCallback((width, height) => {
    if (zoomClientRef.current && initializedRef.current && joinedRef.current) {
      try {
        zoomClientRef.current.updateVideoOptions({
          viewSizes: {
            default: {
              width: width,
              height: height
            }
          }
        });
        console.log(`Updated Zoom dimensions to ${width}x${height}`);
      } catch (error) {
        console.log("Error updating video options:", error);
      }
    }
  }, []);

  const handleLogout = async () => {
    try {
      console.log("Inside logout");
      if (zoomClientRef.current && joinedRef.current) {
        await zoomClientRef.current.leave();
      }

      console.log("Sending logout request...");
      const response = await fetch(`${apiUrl}/logout`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${localStorage.getItem("token")}`
        }
      });
      const data = await response.json();
      console.log("Logout response:", data);

    } catch (err) {
      console.error("Logout error:", err);
    } finally {
      localStorage.removeItem("token");
      window.location.href = "/login";
    }
  };

  // Handle window resize with debouncing
  useEffect(() => {
    let resizeTimeout;

    const handleResize = () => {
      clearTimeout(resizeTimeout);
      resizeTimeout = setTimeout(() => {
        const container = document.querySelector('.zoom-container');
        if (container) {
          const containerRect = container.getBoundingClientRect();

          // Calculate dimensions based on container size with proper aspect ratio
          let newWidth = Math.floor(containerRect.width * 0.98);
          let newHeight = Math.floor(containerRect.height * 0.95);

          // Ensure 16:9 aspect ratio for better video display
          const aspectRatio = 16 / 9;
          const containerAspectRatio = newWidth / newHeight;

          if (containerAspectRatio > aspectRatio) {
            // Container is wider than 16:9, constrain by height
            newWidth = Math.floor(newHeight * aspectRatio);
          } else {
            // Container is taller than 16:9, constrain by width
            newHeight = Math.floor(newWidth / aspectRatio);
          }

          // Minimum dimensions to prevent too small video
          newWidth = Math.max(newWidth, 320);
          newHeight = Math.max(newHeight, 180);

          setDimensions(prevDimensions => {
            // Only update if dimensions actually changed significantly
            const widthDiff = Math.abs(prevDimensions.width - newWidth);
            const heightDiff = Math.abs(prevDimensions.height - newHeight);

            if (widthDiff > 10 || heightDiff > 10) {
              console.log(`Updating dimensions: ${newWidth}x${newHeight}`);
              updateZoomDimensions(newWidth, newHeight);
              return { width: newWidth, height: newHeight };
            }
            return prevDimensions;
          });
        }
      }, 300); // Debounce resize events
    };

    window.addEventListener('resize', handleResize);

    // Initial resize after Zoom is ready
    const initialResizeTimer = setTimeout(() => {
      if (joinedRef.current) {
        handleResize();
      }
    }, 2000);

    return () => {
      window.removeEventListener('resize', handleResize);
      clearTimeout(resizeTimeout);
      clearTimeout(initialResizeTimer);
    };
  }, [updateZoomDimensions]);

  // Cleanup on unmount
  useEffect(() => {
    return () => {
      if (zoomClientRef.current && joinedRef.current) {
        try {
          zoomClientRef.current.leave();
        } catch (err) {
          console.log("Error leaving meeting on unmount:", err);
        }
      }
    };
  }, []);

  useEffect(() => {
    console.log("ZoomComponent useEffect triggered");
    console.log("joinedRef.current:", joinedRef.current);
    console.log("apiUrl:", apiUrl);

    // Prevent multiple API calls
    if (joinedRef.current) {
      console.log("Skipping join meeting - already joined");
      return;
    }

    // Check if apiUrl is available
    if (!apiUrl) {
      console.error("API URL not found. Please check REACT_APP_API_BASE_URL environment variable");
      setError("API URL not configured. Please check environment variables.");
      setIsLoading(false);
      return;
    }

    let isProcessing = false;
    let isCancelled = false;

    const joinMeeting = async () => {
      // Prevent concurrent execution
      if (isProcessing) {
        console.log("Join meeting already in progress, skipping...");
        return;
      }

      console.log("Starting join meeting process...");
      isProcessing = true;

      try {
        if (isCancelled) {
          console.log("Component unmounted during join process");
          return;
        }

        setIsLoading(true);
        setError(null);

        const token = localStorage.getItem("token");
        console.log("Token found:", !!token);

        if (!token) {
          throw new Error("No authentication token found. Please login again.");
        }

        console.log("Fetching Zoom signature from:", `${apiUrl}/zoom-signature`);
        const res = await fetch(`${apiUrl}/zoom-signature`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
        });

        if (isCancelled) return;

        if (!res.ok) {
          const errorResp = await res.json().catch(() => null);
          const errorMessage = errorResp?.message || `HTTP ${res.status}: Failed to get signature from backend`;
          throw new Error(errorMessage);
        }

        const json = await res.json();

        if (!json.success) {
          throw new Error(json.message || "Failed to get Zoom signature");
        }

        const {
          signature,
          sdkKey,
          meetingNumber,
          password,
          userName,
          userEmail = "",
          role,
          registrantToken = "",
          zakToken = "",
        } = json.data;

        if (isCancelled) return;

        console.log("Initializing Zoom client...");

        // Create client only once
        if (!zoomClientRef.current) {
          zoomClientRef.current = ZoomMtgEmbedded.createClient();
        }

        const client = zoomClientRef.current;
        const meetingSDKElement = document.getElementById("meetingSDKElement");

        if (!meetingSDKElement) {
          throw new Error("Meeting SDK element not found");
        }

        // Initialize only once
        if (!initializedRef.current && !isCancelled) {
          await client.init({
            zoomAppRoot: meetingSDKElement,
            language: "en-US",
            patchJsMedia: true,
            leaveOnPageUnload: true,
            customize: {
              video: {
                isResizable: true,
                viewSizes: {
                  default: {
                    width: dimensions.width.toString(),
                    height: dimensions.height.toString()
                  },
                  ribbon: {
                    width: '300',
                    height: '700'
                  }
                }
              },
              meetingInfo: [],
              toolbar: {
                buttons: [],
              },
              // Additional customization to hide more UI elements
              invite: [],
              audioOptions: {
                mute: true,
                unmute: false,
              },
              shareScreen: {
                viewOnly: true,
              },
              // Hide participant list
              participants: {
                popper: {
                  disableDraggable: true
                }
              },
              // Hide chat
              chat: {
                popper: {
                  disableDraggable: true
                }
              }
            },
          });

          if (isCancelled) return;
          initializedRef.current = true;
          console.log("Zoom client initialized successfully");
        }

        // Join only if not already joined and component is still mounted
        if (!joinedRef.current && !isCancelled) {
          console.log("Joining Zoom meeting...");
          await client.join({
            signature,
            sdkKey,
            meetingNumber,
            password,
            userName,
            userEmail,
            role,
            tk: registrantToken,
            zak: zakToken,
          });

          if (isCancelled) return;

          joinedRef.current = true;
          setIsLoading(false);
          console.log("Zoom meeting joined successfully");
          client.on('audio-active-change', (payload) => {
            if (payload.active) {
              // User just connected audio, mute them immediately
              client.audio.mute().catch(console.error);
            }
          });
          //client.audio.mute();
          // Set initial dimensions after joining
          setTimeout(() => {
            if (isCancelled) return;

            const container = document.querySelector('.zoom-container');
            if (container) {
              const containerRect = container.getBoundingClientRect();

              let newWidth = Math.floor(containerRect.width * 0.98);
              let newHeight = Math.floor(containerRect.height * 0.95);

              // Ensure 16:9 aspect ratio
              const aspectRatio = 16 / 9;
              const containerAspectRatio = newWidth / newHeight;

              if (containerAspectRatio > aspectRatio) {
                newWidth = Math.floor(newHeight * aspectRatio);
              } else {
                newHeight = Math.floor(newWidth / aspectRatio);
              }

              // Minimum dimensions
              newWidth = Math.max(newWidth, 320);
              newHeight = Math.max(newHeight, 180);

              console.log(`Setting initial dimensions: ${newWidth}x${newHeight}`);
              updateZoomDimensions(newWidth, newHeight);
              setDimensions({ width: newWidth, height: newHeight });
            }
          }, 1500);
        }

      } catch (err) {
        console.error("Error joining meeting:", err.message || err);
        if (!isCancelled) {
          setError(err.message || "Failed to join meeting");
          setIsLoading(false);
        }
      } finally {
        isProcessing = false;
      }
    };





    // Add a small delay to ensure DOM is ready and check environment
    const joinTimer = setTimeout(() => {
      console.log("Timer triggered, checking conditions...");
      console.log("apiUrl:", apiUrl);
      console.log("localStorage token:", !!localStorage.getItem("token"));

      if (apiUrl && !isCancelled) {
        joinMeeting();
      } else {
        console.log("Conditions not met for joining meeting");
        if (!apiUrl) {
          setError("API URL not configured. Please check REACT_APP_API_BASE_URL environment variable.");
          setIsLoading(false);
        }
      }
    }, 500);

    return () => {
      isCancelled = true;
      clearTimeout(joinTimer);
    };
  }, []); // Empty dependency array - run only once on mount

  return (
    <div className="app-container">
      {/* Header */}
      <header className="app-header">
        <h1>Welcome to Mira Road Jamaat Relay Portal Dashboard</h1>
      </header>

      {/* Main Content */}
      <main className="main-content">
        <div className="zoom-container">
          {isLoading && (
            <div className="loading-overlay">
              <div className="loading-spinner"></div>
              <p>Connecting to meeting...</p>
            </div>
          )}
          {error && (
            <div className="error-overlay">
              <div className="error-message">
                <h3>Connection Error</h3>
                <p>{error}</p>
                <button
                  className="retry-button"
                  onClick={() => window.location.reload()}
                >
                  Retry
                </button>
              </div>
            </div>
          )}
          <div
            id="meetingSDKElement"
            className="zoom-meeting-element"
            style={{ opacity: isLoading ? 0.3 : 1 }}
          ></div>
        </div>
      </main>

      {/* Footer with Logout */}
      <footer className="app-footer">
        <button className="logout-button" onClick={handleLogout}>
          Logout
        </button>
      </footer>
    </div>
  );
}

export default ZoomComponent;