import { DataGrid, type GridColDef, type GridRenderCellParams, type GridRowSelectionModel, type GridRowId } from "@mui/x-data-grid";
import type { DocumentResponse } from "../../types/document";
import { Box, Button, Link, Typography } from "@mui/material";
import ConfirmDeleteDialog from "../dialogs/ConfirmDeleteDialog";
import { useNavigate } from "react-router";
import {
    Delete as DeleteIcon,
    Download as DownloadIcon,
    Preview as PreviewIcon
} from "@mui/icons-material";
import { useState } from "react";

interface Props {
    documents: DocumentResponse[];
    loading: boolean;
    showKnowledgeObject: boolean;
    onPreviewDocument: (document: DocumentResponse) => void;
    onDownloadDocument: (document: DocumentResponse) => void;
    onDeleteDocument?: (document: DocumentResponse) => void;
    selectedIds?: GridRowSelectionModel;
    onSelectedIdsChange?: (selectedIds: GridRowSelectionModel) => void;
    onBulkDownloadDocuments?: (documents: DocumentResponse[]) => void;
    onBulkDeleteDocuments?: (documents: DocumentResponse[]) => void;
}

export default function DocumentsTable({
    documents,
    loading,
    showKnowledgeObject,
    onPreviewDocument,
    onDownloadDocument,
    onDeleteDocument,
    selectedIds,
    onSelectedIdsChange,
    onBulkDownloadDocuments,
    onBulkDeleteDocuments
}: Props) {

    const navigate = useNavigate();
    const showKnowledgeObjectColumn = showKnowledgeObject;
    const showDeleteButton = !showKnowledgeObjectColumn && Boolean(onDeleteDocument);
    const [internalSelectedIds, setInternalSelectedIds] =
        useState<GridRowSelectionModel>({ type: "include", ids: new Set<GridRowId>() });

    const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false);

    const selectionModel = selectedIds ?? internalSelectedIds;
    const selectedRowIds = Array.from(selectionModel.ids ?? []).map(id => String(id));

    const selectedDocuments = documents.filter(document =>
        selectedRowIds.includes(String(document.id))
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

    const columns: GridColDef<DocumentResponse>[] = [
        {
            field: "fileName",
            headerName: "File Name",
            flex: 2
        },
        ...(showKnowledgeObjectColumn
            ? [
                {
                    field: "knowledgeObjectName",
                    headerName: "Knowledge Object",
                    flex: 1,
                    renderCell: (params: GridRenderCellParams<DocumentResponse>) => (
                        <Link
                            component="button"
                            variant="body2"
                            onClick={() =>
                                navigate(`/knowledge-objects/${params.row.knowledgeObjectId}/documents`)
                            }
                            sx={{ cursor: "pointer" }}
                        >
                            {params.value as string}
                        </Link>
                    )
                }
            ]
            : []),
        {
            field: "contentType",
            headerName: "Content Type",
            flex: 1
        },
        {
            field: "fileSize",
            headerName: "Size",
            width: 110,
            valueFormatter: (value) => {

                const bytes = value as number;

                if (bytes < 1024) {
                    return `${bytes} B`;
                }

                if (bytes < 1024 * 1024) {
                    return `${(bytes / 1024).toFixed(1)} KB`;
                }

                return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;

            }
        },
        {
            field: "uploadedAt",
            headerName: "Uploaded",
            width: 105,
            valueFormatter: (value) =>
                new Date(value as string).toLocaleString()
        },
        {
            field: "actions",
            headerName: "Actions",
            width: showDeleteButton ? 225 : 155,
            sortable: false,
            filterable: false,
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
                        variant="outlined"
                        onClick={() =>
                            onPreviewDocument(params.row)
                        }
                        aria-label="Preview document"
                    >
                        <PreviewIcon />
                    </Button>

                    <Button
                        size="small"
                        variant="contained"
                        onClick={() =>
                            onDownloadDocument(params.row)
                        }
                        aria-label="Download document"
                    >
                        <DownloadIcon />
                    </Button>

                    {showDeleteButton && (
                        <Button
                            size="small"
                            color="error"
                            variant="contained"
                            onClick={() =>
                                onDeleteDocument?.(params.row)
                            }
                            aria-label="Delete document"
                        >
                            <DeleteIcon />
                        </Button>
                    )}

                </div>
                
            )
        }
    ];

    const hasSelection = selectedDocuments.length > 0;

    const handleBulkDeleteClick = () => {
        if (selectedDocuments.length > 0) {
            setConfirmDeleteOpen(true);
        }
    };

    const handleConfirmBulkDelete = () => {
        setConfirmDeleteOpen(false);
        onBulkDeleteDocuments?.(selectedDocuments);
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
                    {hasSelection ? `${selectedDocuments.length} selected` : "No selection"}
                </Typography>

                <Box sx={{ display: "flex", gap: 1 }}>
                    {hasSelection && (
                        <>
                            <Button
                                size="small"
                                startIcon={<DownloadIcon />}
                                onClick={() => onBulkDownloadDocuments?.(selectedDocuments)}
                            >
                                Download
                            </Button>

                            {onBulkDeleteDocuments && (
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
                rows={documents}
                columns={columns}
                loading={loading}
                autoHeight
                checkboxSelection
                disableRowSelectionOnClick
                disableRowSelectionExcludeModel
                getRowId={(row) => row.id}
                rowSelectionModel={selectionModel}
                onRowSelectionModelChange={handleSelectionChange}
                pageSizeOptions={[5, 10, 20]}
                initialState={{
                    pagination: {
                        paginationModel: {
                            pageSize: 10,
                            page: 0
                        }
                    }
                }}
            />

            <ConfirmDeleteDialog
                open={confirmDeleteOpen}
                title={`Delete ${selectedDocuments.length} document${selectedDocuments.length === 1 ? "" : "s"}?`}
                message="This action cannot be undone."
                onCancel={() => setConfirmDeleteOpen(false)}
                onConfirm={handleConfirmBulkDelete}
            />
        </Box>
    );
}