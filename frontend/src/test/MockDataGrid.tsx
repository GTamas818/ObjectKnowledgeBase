import type { ReactNode } from "react";

type GridRow = Record<string, unknown>;

type GridColumn = {
    field: string;
    headerName?: string;
    renderCell?: (params: never) => ReactNode;
};

type SelectionModel = {
    ids?: Set<unknown>;
};

type Props = {
    rows: GridRow[];
    columns: GridColumn[];
    getRowId?: (row: never) => string | number;
    rowSelectionModel?: SelectionModel;
    onRowSelectionModelChange?: (selection: { type: "include"; ids: Set<unknown> }) => void;
};

export default function MockDataGrid({
    rows,
    columns,
    getRowId,
    rowSelectionModel,
    onRowSelectionModelChange
}: Props) {
    const selectedIds = rowSelectionModel?.ids ?? new Set<unknown>();

    return (
        <div aria-label="Data grid">
            {rows.map(row => {
                const id = getRowId ? getRowId(row as never) : row.id as string | number;
                const label = String(row.fileName ?? row.displayName ?? row.name ?? id);

                return (
                    <div key={id} data-testid={`grid-row-${id}`}>
                        <label>
                            <input
                                type="checkbox"
                                aria-label={`Select ${label}`}
                                checked={selectedIds.has(id)}
                                onChange={(event) => {
                                    const ids = new Set(selectedIds);
                                    if (event.target.checked) {
                                        ids.add(id);
                                    } else {
                                        ids.delete(id);
                                    }
                                    onRowSelectionModelChange?.({ type: "include", ids });
                                }}
                            />
                            {label}
                        </label>
                        {columns.map(column => (
                            <div key={column.field}>
                                {column.headerName && <span>{column.headerName}: </span>}
                                {column.renderCell
                                    ? column.renderCell({ row, value: row[column.field] } as never)
                                    : String(row[column.field] ?? "")}
                            </div>
                        ))}
                    </div>
                );
            })}
        </div>
    );
}
