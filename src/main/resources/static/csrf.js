(() => {
  const originalFetch = window.fetch.bind(window);
  window.fetch = (input, init = {}) => {
    const method = (init.method || (input instanceof Request ? input.method : "GET")).toUpperCase();
    const url = new URL(input instanceof Request ? input.url : input, window.location.href);
    if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method) && url.origin === window.location.origin) {
      const token = document.cookie.split(";").map(v => v.trim()).find(v => v.startsWith("XSRF-TOKEN="))?.slice("XSRF-TOKEN=".length);
      const headers = new Headers(init.headers || (input instanceof Request ? input.headers : undefined));
      if (token) headers.set("X-XSRF-TOKEN", decodeURIComponent(token));
      init = { ...init, headers };
    }
    return originalFetch(input, init);
  };
})();
