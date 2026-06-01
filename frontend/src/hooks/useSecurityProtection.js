import { useEffect } from 'react';

/**
 * Custom hook for security protection
 * Disables right-click, keyboard shortcuts, and dev tools detection
 * Extracted from Dashboard component for reusability
 */
export const useSecurityProtection = () => {
  useEffect(() => {
    // Disable right-click
    const disableContextMenu = (e) => {
      e.preventDefault();
      e.stopPropagation();
      return false;
    };

    // Disable keyboard shortcuts
    const disableShortcuts = (e) => {
      // F12, Ctrl+Shift+I/J/C/K, Ctrl+U/S/A/P/F, Alt+F4/Tab, F5, Ctrl+R
      if (
        e.key === "F12" ||
        (e.ctrlKey && e.shiftKey && ["I", "J", "C", "K"].includes(e.key.toUpperCase())) ||
        (e.ctrlKey && ["U", "S", "A", "P", "F"].includes(e.key.toUpperCase())) ||
        (e.altKey && ["F4", "Tab"].includes(e.key)) ||
        e.key === "F5" ||
        (e.ctrlKey && (e.key === "r" || e.key === "R"))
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

    // Developer tools detection
    const devtools = {
      open: false,
      orientation: null
    };

    const checkDevTools = setInterval(() => {
      if (window.outerHeight - window.innerHeight > 160 || window.outerWidth - window.innerWidth > 160) {
        if (!devtools.open) {
          devtools.open = true;
          if (process.env.NODE_ENV === 'development') {
            console.clear();
            console.log("Developer tools detected!");
          }
        }
      } else {
        devtools.open = false;
      }
    }, 500);

    // Disable console in production only
    if (process.env.NODE_ENV === 'production' && typeof console !== "undefined") {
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
      clearInterval(checkDevTools);
    };
  }, []);
};

export default useSecurityProtection;
