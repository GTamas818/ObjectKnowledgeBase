import { Button } from "@mui/material";
import { DataGrid, type GridColDef } from "@mui/x-data-grid";
import { useNavigate } from "react-router";
import type { MlModelResponse } from "../../types/mlModel";

interface Props {
    loading: boolean;
    models: MlModelResponse[];
    onDelete: (model: MlModelResponse) => void;
    onEdit: (model: MlModelResponse) => void;
}

export default function MlModelsTable({
    loading,
    models,
    onEdit,
    onDelete
}: Props) {

    const navigate = useNavigate();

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
            width: 330,
            sortable: false,
            align: "center",
            headerAlign: "center",

            renderCell: (params) => (

                <div
                    style={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        gap: "8px",
                        width: "100%",
                        height: "100%"
                    }}
                >

                    <Button
                        size="small"
                        variant="contained"
                        onClick={() => onEdit(params.row)}
                    >
                        Edit
                    </Button>

                    <Button
                        color="error"
                        variant="contained"
                        size="small"
                        onClick={() => onDelete(params.row)}
                    >
                        Delete
                    </Button>

                    <Button
                        size="small"
                        variant="outlined"
                        onClick={() => navigate(`/knowledge-objects/by-model/${params.row.id}`)}
                    >
                        Knowledge Objects
                    </Button>

                </div>

            )
        }
    ];

    return (
        <div style={{ height: 500, width: "100%", marginTop: 30 }}>
            <DataGrid
                loading={loading}
                rows={models}
                columns={columns}
                getRowId={(row) => row.id}
            />
        </div>
    );
}