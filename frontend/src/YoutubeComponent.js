import React, { useEffect, useRef } from 'react';
import Plyr from 'plyr';
import 'plyr/dist/plyr.css';

const YouTubeLiveComponent = () => {
    const containerRef = useRef(null);
    const playerRef = useRef(null);

    useEffect(() => {
        playerRef.current = new Plyr(containerRef.current, {
            controls: [
                'play-large',
                'play',
                'progress',
                'current-time',
                'mute',
                'volume',
                'captions',
                'pip',
                'airplay',
                // Don't use fullscreen if fs=0 in query
                'fullscreen'
            ],
            youtube: {
                autoplay: 0,
                controls: 0,
                disablekb: 1,
                playsinline: 1,
                cc_load_policy: 0,
                cc_lang_pref: 'auto',
                rel: 0,
                showinfo: 0,
                iv_load_policy: 3,
                modestbranding: 1,
                noCookie: false,
            }
        });

        return () => playerRef.current?.destroy();
    }, []);

    return (
        <div style={{ maxWidth: '960px', margin: 'auto' }}>
            <div
                ref={containerRef}
                data-plyr-provider="youtube"
                data-plyr-embed-id="wE23Nlmp-X8"
                style={{ aspectRatio: '16 / 9' }}
            />
        </div>
    );
};

export default YouTubeLiveComponent;
