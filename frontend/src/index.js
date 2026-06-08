import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import { applyDynamicTheme } from './utils/themeConfig';

// Apply dynamic theme based on environment variable
applyDynamicTheme();

const root = ReactDOM.createRoot(document.getElementById('root'));
root.render(<App />);