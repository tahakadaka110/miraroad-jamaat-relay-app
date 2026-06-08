/**
 * Dynamic Theme Configuration
 * This utility generates theme CSS variables based on a primary color from .env
 */

/**
 * Converts hex color to RGB values
 * @param {string} hex - Hex color code (e.g., "#800020")
 * @returns {object} RGB values {r, g, b}
 */
function hexToRgb(hex) {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
  return result
    ? {
        r: parseInt(result[1], 16),
        g: parseInt(result[2], 16),
        b: parseInt(result[3], 16),
      }
    : null;
}

/**
 * Lightens or darkens a color
 * @param {string} hex - Hex color code
 * @param {number} percent - Percentage to lighten (positive) or darken (negative)
 * @returns {string} New hex color
 */
function adjustColor(hex, percent) {
  const rgb = hexToRgb(hex);
  if (!rgb) return hex;

  const adjust = (val) => {
    const adjusted = Math.round(val + (percent / 100) * (percent > 0 ? 255 - val : val));
    return Math.max(0, Math.min(255, adjusted));
  };

  const r = adjust(rgb.r);
  const g = adjust(rgb.g);
  const b = adjust(rgb.b);

  return `#${((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1)}`;
}

/**
 * Applies dynamic theme based on primary color from environment variable
 */
export function applyDynamicTheme() {
  // Get primary color from environment variable (default to maroon if not set)
  const primaryColor = process.env.REACT_APP_PRIMARY_COLOR || '#800020';

  // Generate color variations
  const primaryDark = adjustColor(primaryColor, -20);
  const primaryLight = adjustColor(primaryColor, 15);
  const primaryLighter = adjustColor(primaryColor, 25);

  // Convert to RGB for rgba usage
  const rgb = hexToRgb(primaryColor);
  const rgbString = rgb ? `${rgb.r}, ${rgb.g}, ${rgb.b}` : '128, 0, 32';

  // Create CSS custom properties
  const root = document.documentElement;

  root.style.setProperty('--primary-color', primaryColor);
  root.style.setProperty('--primary-dark', primaryDark);
  root.style.setProperty('--primary-light', primaryLight);
  root.style.setProperty('--primary-lighter', primaryLighter);
  root.style.setProperty('--primary-rgb', rgbString);

  // Gradient colors
  root.style.setProperty('--gradient-header', `linear-gradient(135deg, ${primaryColor} 0%, ${primaryDark} 100%)`);
  root.style.setProperty('--gradient-footer', `linear-gradient(135deg, ${primaryColor} 0%, ${primaryDark} 100%)`);

  // Border colors with alpha transparency
  root.style.setProperty('--border-primary', `rgba(${rgbString}, 0.15)`);
  root.style.setProperty('--border-primary-light', `rgba(${rgbString}, 0.1)`);
  root.style.setProperty('--border-primary-dark', `rgba(${rgbString}, 0.3)`);

  // Shadow colors with alpha transparency
  root.style.setProperty('--shadow-primary', `rgba(${rgbString}, 0.2)`);
  root.style.setProperty('--shadow-primary-light', `rgba(${rgbString}, 0.1)`);
  root.style.setProperty('--shadow-primary-dark', `rgba(${rgbString}, 0.3)`);
  root.style.setProperty('--shadow-primary-strong', `rgba(${rgbString}, 0.4)`);

  // Additional UI element colors
  root.style.setProperty('--hover-background', `rgba(${rgbString}, 0.05)`);
  root.style.setProperty('--active-background', `rgba(${rgbString}, 0.1)`);
  root.style.setProperty('--focus-ring', `rgba(${rgbString}, 0.15)`);

  console.log(`✅ Dynamic theme applied with primary color: ${primaryColor}`);
}

/**
 * Gets the current theme primary color
 * @returns {string} Current primary color hex value
 */
export function getCurrentThemeColor() {
  return getComputedStyle(document.documentElement)
    .getPropertyValue('--primary-color')
    .trim() || process.env.REACT_APP_PRIMARY_COLOR || '#800020';
}

/**
 * Resets theme to default (maroon)
 */
export function resetTheme() {
  // Manually set the default color and apply theme
  const root = document.documentElement;
  const defaultColor = '#800020';
  const primaryDark = adjustColor(defaultColor, -20);
  const primaryLight = adjustColor(defaultColor, 15);
  const rgb = hexToRgb(defaultColor);
  const rgbString = rgb ? `${rgb.r}, ${rgb.g}, ${rgb.b}` : '128, 0, 32';

  root.style.setProperty('--primary-color', defaultColor);
  root.style.setProperty('--primary-dark', primaryDark);
  root.style.setProperty('--primary-light', primaryLight);
  root.style.setProperty('--primary-rgb', rgbString);

  console.log(`✅ Theme reset to default: ${defaultColor}`);
}

const themeUtils = { applyDynamicTheme, getCurrentThemeColor, resetTheme };
export default themeUtils;
