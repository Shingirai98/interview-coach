import type { Metadata } from "next";
import { Inter, JetBrains_Mono } from "next/font/google";
import Link from "next/link";
import "./globals.css";

const inter = Inter({ subsets: ["latin"], variable: "--font-inter" });
const jetbrains = JetBrains_Mono({ subsets: ["latin"], variable: "--font-jetbrains" });

export const metadata: Metadata = {
  title: "Interview Coach",
  description: "Zero to hero at technical interviews — system design first.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${inter.variable} ${jetbrains.variable}`}>
      <body className="min-h-screen antialiased">
        <header className="border-b border-line">
          <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
            <Link href="/" className="group flex items-baseline gap-2">
              <span className="font-mono text-sm font-semibold tracking-widest text-accent">
                &gt;_
              </span>
              <span className="text-lg font-semibold tracking-tight group-hover:text-accent">
                Interview Coach
              </span>
            </Link>
            <nav className="flex items-center gap-6 font-mono text-xs tracking-wider text-muted">
              <Link href="/" className="hover:text-fg">
                DASHBOARD
              </Link>
              <Link href="/system-design" className="hover:text-fg">
                SYSTEM DESIGN
              </Link>
              <span className="cursor-not-allowed opacity-40" title="Coming in M3">
                COACH
              </span>
            </nav>
          </div>
        </header>
        <main className="mx-auto max-w-6xl px-6 py-10">{children}</main>
      </body>
    </html>
  );
}
