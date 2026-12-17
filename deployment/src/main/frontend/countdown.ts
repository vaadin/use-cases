/**
 * Browser half of Countdown: shows the time left until a deadline as mm:ss
 * and updates it every second, without server round trips.
 */

interface CountdownElement extends HTMLElement {
  __countdown?: number;
}

export function start(element: CountdownElement, deadline: number): void {
  window.clearInterval(element.__countdown);
  const tick = () => {
    if (!element.isConnected) {
      window.clearInterval(element.__countdown);
      return;
    }
    const seconds = Math.max(0, Math.floor((deadline - Date.now()) / 1000));
    const mm = String(Math.floor(seconds / 60)).padStart(2, '0');
    const ss = String(seconds % 60).padStart(2, '0');
    element.textContent = `${mm}:${ss}`;
  };
  element.__countdown = window.setInterval(tick, 1000);
  tick();
}
