import { DataGrid, type GridColDef, type GridRenderCellParams, type GridRowId, type GridRowSelectionModel } from "@mui/x-data-grid";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";
import { Box, Button, Typography } from "@mui/material";
import { useNavigate } from "react-router";
import ConfirmDeleteDialog from "../dialogs/ConfirmDeleteDialog";
import { useState } from "react";
import {
    Edit as EditIcon,
    Delete as DeleteIcon
} from "@mui/icons-material";

interface Props {
    loading: boolean;
    knowledgeObjects: KnowledgeObjectResponse[];
    showMlModel: boolean;
    onDelete: (model: KnowledgeObjectResponse) => void;
    onEdit: (model: KnowledgeObjectResponse) => void;
    selectedIds?: GridRowSelectionModel;
    onSelectedIdsChange?: (selectedIds: GridRowSelectionModel) => void;
    onBulkEditKnowledgeObjects?: (knowledgeObjects: KnowledgeObjectResponse[]) => void;
    onBulkDeleteKnowledgeObjects?: (knowledgeObjects: KnowledgeObjectResponse[]) => void;
}

export default function KnowledgeObjectsTable({
    loading,
    knowledgeObjects,
    showMlModel,
    onEdit,
    onDelete,
    selectedIds,
    onSelectedIdsChange,
    onBulkEditKnowledgeObjects,
    onBulkDeleteKnowledgeObjects
}: Props) {

    const navigate = useNavigate();
    const showMlModelColumn = showMlModel;

    const [internalSelectedIds, setInternalSelectedIds] =
        useState<GridRowSelectionModel>({ type: "include", ids: new Set<GridRowId>() });

    const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false);

    const selectionModel = selectedIds ?? internalSelectedIds;
    const selectedRowIds = Array.from(selectionModel.ids ?? []).map(id => String(id));

    const selectedKnowledgeObjects = knowledgeObjects.filter(knowledgeObject =>
        selectedRowIds.includes(String(knowledgeObject.id))
    );

    const handleSelectionChange = (newSelection: GridRowSelectionModel) => {
        const normalizedSelection = {
            type: newSelection.type ?? "include",
            ids: new Set<GridRowId>(Array.from(newSelection.ids ?? []))
        } as GridRowSelectionModel;

        if (selectedIds === undefined) {
            setInternalSelectedIds(normalizedSelection);
        }

        onSelectedIdsChange?.(normalizedSelection);
    };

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
        ...(showMlModelColumn
            ? [
                {
                    field: "modelName",
                    headerName: "ML Model",
                    width: 180,

                    renderCell: (params: GridRenderCellParams<KnowledgeObjectResponse>) => (
                        `${params.row.modelName} - ${params.row.modelVersion}`
                    )
                },
            ]
            : []),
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

    const hasSelection = selectedKnowledgeObjects.length > 0;

    const handleBulkDeleteClick = () => {
        if (selectedKnowledgeObjects.length > 0) {
            setConfirmDeleteOpen(true);
        }
    };

    const handleConfirmBulkDelete = () => {
        setConfirmDeleteOpen(false);
        onBulkDeleteKnowledgeObjects?.(selectedKnowledgeObjects);
    };

    return (
        <Box sx={{ display: "flex", flexDirection: "column", gap: 1 }}>
            <Box
                sx={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    px: 1.5,
                    py: 1,
                    border: "1px solid",
                    borderColor: "divider",
                    borderRadius: 1,
                    bgcolor: "background.paper"
                }}
            >
                <Typography variant="body2" color="text.secondary">
                    {hasSelection ? `${selectedKnowledgeObjects.length} selected` : "No selection"}
                </Typography>

                <Box sx={{ display: "flex", gap: 1 }}>
                    {hasSelection && (
                        <>
                            <Button
                                size="small"
                                startIcon={<EditIcon />}
                                onClick={() => onBulkEditKnowledgeObjects?.(selectedKnowledgeObjects)}
                            >
                                Edit
                            </Button>

                            {onBulkDeleteKnowledgeObjects && (
                                <Button
                                    size="small"
                                    color="error"
                                    startIcon={<DeleteIcon />}
                                    onClick={handleBulkDeleteClick}
                                >
                                    Delete
                                </Button>
                            )}

                            <Button
                                size="small"
                                variant="outlined"
                                onClick={() => handleSelectionChange({ type: "include", ids: new Set<number>() })}
                            >
                                Clear Selection
                            </Button>
                        </>
                    )}
                </Box>
            </Box>
                        

            <DataGrid
                loading={loading}
                rows={knowledgeObjects}
                columns={columns}
                getRowId={(row) => row.id}
                checkboxSelection
                disableRowSelectionOnClick
                disableRowSelectionExcludeModel
                rowSelectionModel={selectionModel}
                onRowSelectionModelChange={handleSelectionChange}
            />

            <ConfirmDeleteDialog
                open={confirmDeleteOpen}
                title={`Delete ${selectedKnowledgeObjects.length} Knowledge Object${selectedKnowledgeObjects.length === 1 ? "" : "s"}?`}
                message="Are you sure you want to delete the selected knowledge object(s)? This action cannot be undone."
                onCancel={() => setConfirmDeleteOpen(false)}
                onConfirm={handleConfirmBulkDelete}
            />
        </Box>
    );
}