import { Role } from "./Role";

export interface MagicSettings {
	magicMode: boolean;
	magicCursorTrail: boolean;
	magicCheckFairy: boolean;
	magicCheckDust: boolean;
	magicBackground: boolean;
	magicBackgroundIntensity: number;
}

export interface Me extends MagicSettings {
	id: string;
	name: string;
	email: string;
	createdAt: Date;
	updatedAt: Date;
	activeHouseholdId: string;
	role: Role;
	platformAdmin?: boolean;
}
