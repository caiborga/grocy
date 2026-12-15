export interface TodoDetails {
    priority: "HIGH" | "NORMAL" | "LOW";
    groupName: string | null;
    dueAt: string | null;
}

export interface Item {
    todo?: TodoDetails | null;
	title: string;
	checked?: boolean;
	quantity?: number | null;
	unitText?: string | null;
	brand?: string | null;
	sourceRecipeId?: string;
	sourceRecipeTitle?: string;
}
