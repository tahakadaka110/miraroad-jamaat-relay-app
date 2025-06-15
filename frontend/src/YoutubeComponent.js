import React, { useEffect, useRef } from 'react';
import Plyr from 'plyr';
import 'plyr/dist/plyr.css';
import "./YoutubeComponent.css"

const YouTubeLiveComponent = () => {
    const containerRef = useRef(null);
    const playerRef = useRef(null);

    useEffect(() => {
        playerRef.current = new Plyr(containerRef.current, {
            controls: [
                'play-large', 'play', 'progress', 'current-time',
                'mute', 'volume', 'captions', 'pip', 'airplay', 'fullscreen'
            ],
            youtube: {
                autoplay: 0,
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

        return () => playerRef.current?.destroy();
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
                    height: '120%',          // Make iframe larger
                    marginTop: '-10%'        // Shift up to crop top
                }}
            />
        </div>
    );
};


export default YouTubeLiveComponent;
