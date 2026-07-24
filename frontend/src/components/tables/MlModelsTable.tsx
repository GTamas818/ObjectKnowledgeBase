import { Button } from "@mui/material";
import { DataGrid, type GridColDef } from "@mui/x-data-grid";
import type { MlModelResponse } from "../../api/mlModelApi";

interface Props {
    models: MlModelResponse[];
    onDelete: (id: number) => void;
    onEdit: (model: MlModelResponse) => void;
}

export default function MlModelsTable({
    models,
    onEdit,
    onDelete
}: Props) {

    const columns: GridColDef[] = [
        {
            field: "id",
            headerName: "ID",
            width: 80
        },
        {
            field: "name",
            headerName: "Name",
            width: 180
        },
        {
            field: "version",
            headerName: "Version",
            width: 120
        },
        {
            field: "description",
            headerName: "Description",
            width: 300,
            flex: 1
        },
        {
            field: "actions",
            headerName: "Actions",
            width: 200,
            sortable: false,

            renderCell: (params) => (
                <>
                    <Button
                        size="small"
                        variant="contained"
                        onClick={() => onEdit(params.row)}
                        sx={{ mr: 1 }}
                    >
                        Edit
                    </Button>

                    <Button
                        color="error"
                        variant="contained"
                        size="small"
                        onClick={() => onDelete(params.row.id)}
                    >
                        Delete
                    </Button>
                </>
            )
        }
    ];

    return (
        <div style={{ height: 500, width: "100%", marginTop: 30 }}>
            <DataGrid
                rows={models}
                columns={columns}
                getRowId={(row) => row.id}
            />
        </div>
    );
}