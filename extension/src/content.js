(() => {
  if (!location.href.includes('/archeologie/metaaldetectievondstmeldingen')) return;
  console.log('[MetalFinds] content script active');

  // Prototype only: selector mapping TODO based on stable form identifiers
  // This intentionally does not auto-submit.
  const badge = document.createElement('div');
  badge.textContent = 'Metal Finds Assist actief (prototype)';
  Object.assign(badge.style, {
    position: 'fixed',
    right: '12px',
    bottom: '12px',
    zIndex: '99999',
    background: '#5b2c83',
    color: 'white',
    padding: '8px 10px',
    borderRadius: '8px',
    fontFamily: 'sans-serif',
    fontSize: '12px'
  });
  document.body.appendChild(badge);
})();
