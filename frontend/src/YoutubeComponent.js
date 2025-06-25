import React, { useEffect, useRef } from 'react';
import Plyr from 'plyr';
import 'plyr/dist/plyr.css';
import "./YoutubeComponent.css"

const YouTubeLiveComponent = ({ videoId }) => {
    const containerRef = useRef(null);
    const playerRef = useRef(null);

    useEffect(() => {
        const player = new Plyr(containerRef.current, {
            controls: [
                'progress', 'current-time','play','play-large',
                'mute', 'volume', 'captions', 'pip', 'airplay', 'fullscreen'
            ],
            autoplay: true,
            muted: false,
            youtube: {
                autoplay: 1,
                controls: 0,
                disablekb: 1,
                playsinline: 1,
                cc_load_policy: 0,
                rel: 0,
                showinfo: 0,
                iv_load_policy: 3,
                modestbranding: 1,
                noCookie: true,
            }
        });

        playerRef.current = player;

        // 👇 Prevent pausing
        player.on('pause', () => {
            player.play(); // Automatically resumes if paused
        });

        // Disable right-click on the entire window
        const disableContextMenu = (e) => {
            e.preventDefault();
        };
        window.addEventListener("contextmenu", disableContextMenu);

        return () => {
            window.removeEventListener("contextmenu", disableContextMenu);
            player.destroy();
        };
    }, []);

    return (
        <div style={{
            width: '100%',
            height: '100%',
            position: 'relative',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            overflow: 'hidden'
        }}>
            <div
                ref={containerRef}
                data-plyr-provider="youtube"
                data-plyr-embed-id={videoId}
                style={{
                    width: '100%',
                    height: '100%',
                    aspectRatio: '16 / 9'
                }}
            />
        </div>
    );
};

export default YouTubeLiveComponent;
