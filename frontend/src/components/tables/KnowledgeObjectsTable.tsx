import { DataGrid, type GridColDef } from "@mui/x-data-grid";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";
import { Button } from "@mui/material";
import { useNavigate } from "react-router";

interface Props {
    loading: boolean;
    knowledgeObjects: KnowledgeObjectResponse[];
    onDelete: (model: KnowledgeObjectResponse) => void;
    onEdit: (model: KnowledgeObjectResponse) => void;
}

export default function KnowledgeObjectsTable({
    loading,
    knowledgeObjects,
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
            field: "displayName",
            headerName: "Display Name",
            width: 180
        },
        {
            field: "mlLabel",
            headerName: "ML Label",
            width: 120
        },
        {
            field: "modelName",
            headerName: "ML Model",
            width: 180,

            renderCell: (params) => (
                `${params.row.modelName} - ${params.row.modelVersion}`
            )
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
            width: 280,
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
                        onClick={() =>
                            navigate(
                                `/knowledge-objects/${params.row.id}/documents`
                            )
                        }
                    >
                        Documents
                    </Button>

                </div>
                    
            )
        }
    ];

    return (
        <div style={{ height: 500, width: "100%", marginTop: 30 }}>
            <DataGrid
                loading={loading}
                rows={knowledgeObjects}
                columns={columns}
                getRowId={(row) => row.id}
            />
        </div>
    );
}