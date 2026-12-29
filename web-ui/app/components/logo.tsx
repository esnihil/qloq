import type { ComponentPropsWithRef } from "react";

// Monochrome Qloq geometric mark rendered with currentColor.
export default function Logo(props: ComponentPropsWithRef<"svg">) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="24 24 144 144"
      width="256"
      height="256"
      fill="currentColor"
      {...props}
    >
      <path d="M88 32 H104 V65 L96 73 L88 65 Z" />
      <path d="M88 158.5 V116.5 L96 108.5 L104 116.5 V158.5 Z" />
      <path d="M34 83 H70 L77.5 90.5 L55 113 H34 Z" />
      <path d="M158 83 H122 L114.5 90.5 L137 113 H158 Z" />
      <path d="M48 54 L58 44.5 L96 82.5 L134 44.5 L144 54 V77 H118.5 L104.5 91 L142 128.5 V146.5 L133.5 155 L111.5 133 V113.5 L96 98 L80.5 113.5 V133 L58.5 155 L50 146.5 V128.5 L87.5 91 L73.5 77 H48 Z" />
    </svg>
  );
}
