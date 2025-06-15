import React, { useEffect, useRef } from 'react';
import Plyr from 'plyr';
import 'plyr/dist/plyr.css';
import "./YoutubeComponent.css"

const YouTubeLiveComponent = () => {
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
            maxWidth: '960px',
            margin: 'auto',
            height: '540px',        // Fixed height for cropping
            overflow: 'hidden'      // Hide overflow
        }}>
            <div
                ref={containerRef}
                data-plyr-provider="youtube"
                data-plyr-embed-id="b6DrMMHFiL0"
                style={{
                    aspectRatio: '16 / 9',
                    height: '100%',          // Make iframe larger
                    //marginTop: '-10%'        // Shift up to crop top
                }}
            />
        </div>
    );
};


export default YouTubeLiveComponent;