import React, { useEffect, useRef, useState } from "react";
import ZoomMtgEmbedded from "@zoom/meetingsdk/embedded";
import "./ZoomComponent.css";

function ZoomComponent() {
  const zoomClientRef = useRef(null);
  const initializedRef = useRef(false);
  const apiUrl = process.env.REACT_APP_API_BASE_URL;

  useEffect(() => {
    const joinMeeting = async () => {
      try {
        const token = localStorage.getItem("token");
        if (!token) {
          console.error("No token found. User might not be authenticated.");
          return;
        }

        const res = await fetch(`${apiUrl}/zoom-signature`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
        });

        if (!res.ok) {
          // Try to parse error message from response body if any
          const errorResp = await res.json().catch(() => null);
          const errorMessage =
            errorResp?.message || "Failed to get signature from backend";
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

        if (!zoomClientRef.current) {
          zoomClientRef.current = ZoomMtgEmbedded.createClient();
        }

        const client = zoomClientRef.current;
        const meetingSDKElement = document.getElementById("meetingSDKElement");

        if (!initializedRef.current) {
          await client.init({
            zoomAppRoot: meetingSDKElement,
            language: "en-US",
            patchJsMedia: true,
            leaveOnPageUnload: true,
            customize: {
              meetingInfo: [],
              toolbar: {
                buttons: [],
              },
            },
          });
          initializedRef.current = true;
        }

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

        console.log("Zoom meeting joined successfully");
      } catch (err) {
        console.error("Error joining meeting:", err.message || err);
      }
    };

    joinMeeting();
  }, [apiUrl]);

  return (
    <div className="zoom-container">
      <div id="meetingSDKElement" className="zoom-meeting-element"></div>
    </div>
  );
}

export default ZoomComponent;
