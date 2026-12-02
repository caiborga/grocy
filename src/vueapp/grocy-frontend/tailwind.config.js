/** @type {import('tailwindcss').Config} */
export default {
	content: [
		"./index.html",
		"./src/**/*.{vue,js,ts,jsx,tsx}"
	],
	theme: {
		extend: {
			ringColor: ({ theme }) => ({
				DEFAULT: theme("colors.primary.DEFAULT")
			}),
			borderColor: {
				DEFAULT: "#e6dee3"
			},
			colors: {
				ink: "#26212a",
				muted: "#675e69",
				surface: "#ffffff",
				bg: "#f7f3ef",
				primary: {
					DEFAULT: "#704660",
					hover: "#583149",
					soft: "#f4ebf0",
					deep: "#4c2b42"
				},
				border: "rgba(38, 33, 42, 0.08)",
				danger: "#dc2626",
				success: "#059669"
			},
			fontFamily: {
				display: ["Figtree", "ui-sans-serif", "system-ui", "sans-serif"],
				sans: ["Figtree", "ui-sans-serif", "system-ui", "sans-serif"]
			},
			boxShadow: {
				panel: "0 1px 2px rgba(38, 33, 42, 0.04), 0 8px 24px rgba(112, 70, 96, 0.06)",
				nav: "0 10px 30px rgba(38, 33, 42, 0.1)",
				lift: "0 16px 40px rgba(112, 70, 96, 0.14)"
			},
			borderRadius: {
				panel: "1.25rem"
			}
		}
	},
	plugins: []
};
