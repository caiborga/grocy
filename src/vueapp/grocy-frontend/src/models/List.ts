export interface List {
    id: string,
    householdId: string,
    title: string,
    todo: boolean,
    groupNotes?: Record<string, string>,
    archived: boolean,
    stats: ListStats,
    isDefault: boolean
}

export interface ListStats{
    total: number,
    checked: number
}
