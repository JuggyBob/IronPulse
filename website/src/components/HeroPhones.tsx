import { useEffect, useRef } from "react";

interface Props { base: string; }

function Phone({ img, alt, className }: { img: string; alt: string; className?: string }) {
  return (
    <div className={"phone " + (className ?? "")}>
      <span className="side-btn power" />
      <span className="side-btn vol" />
      <span className="side-btn left" />
      <div className="phone-screen">
        <img src={img} alt={alt} loading="eager" />
      </div>
    </div>
  );
}

export default function HeroPhones({ base }: Props) {
  const tiltRef = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const el = tiltRef.current;
    if (!el) return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    // Tilt only while the pointer is over the phones themselves, with clamped angles and
    // frame-lerped motion. Listening on the whole window with unclamped ratios made the
    // cluster swing to extremes (reading as flips) whenever the pointer moved elsewhere.
    let raf = 0;
    let active = false;
    let targetX = 0;
    let targetY = 0;
    let curX = 0;
    let curY = 0;
    const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
    const loop = () => {
      curX += (targetX - curX) * 0.12;
      curY += (targetY - curY) * 0.12;
      el.style.transform = "rotateY(" + curX.toFixed(2) + "deg) rotateX(" + curY.toFixed(2) + "deg)";
      if (active || Math.abs(targetX - curX) > 0.01 || Math.abs(targetY - curY) > 0.01) {
        raf = requestAnimationFrame(loop);
      } else {
        el.style.transform = "";
        raf = 0;
      }
    };
    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse" && e.pointerType !== "pen") return;
      const r = el.getBoundingClientRect();
      const x = clamp((e.clientX - r.left) / Math.max(r.width, 1) - 0.5, -0.5, 0.5);
      const y = clamp((e.clientY - r.top) / Math.max(r.height, 1) - 0.5, -0.5, 0.5);
      targetX = x * 7;
      targetY = -y * 6;
      active = true;
      if (!raf) raf = requestAnimationFrame(loop);
    };
    const onLeave = () => {
      active = false;
      targetX = 0;
      targetY = 0;
      if (!raf) raf = requestAnimationFrame(loop);
    };
    el.addEventListener("pointermove", onMove);
    el.addEventListener("pointerleave", onLeave);
    return () => {
      el.removeEventListener("pointermove", onMove);
      el.removeEventListener("pointerleave", onLeave);
      cancelAnimationFrame(raf);
    };
  }, []);
  return (
    <div className="hero-phones" aria-label="IronPulse screenshots in phone frames">
      <div className="phone-tilt" ref={tiltRef}>
        <Phone className="phone--back-left" img={base + "screenshots/03-routine-editor.webp"} alt="" />
        <Phone className="phone--back-right" img={base + "screenshots/05-progress-chart.webp"} alt="" />
        <Phone className="phone--front" img={base + "screenshots/01-home.webp"} alt="IronPulse home screen with today’s workout, training numbers and streak" />
      </div>
      <div className="float-chip chip-a">
        <span className="dot" />
        <span>1,334 exercises<small>Animated, instructed, in 8 languages</small></span>
      </div>
      <div className="float-chip chip-b">
        <span className="dot" />
        <span>Works fully offline<small>No account · no tracking · no server copy</small></span>
      </div>
    </div>
  );
}
