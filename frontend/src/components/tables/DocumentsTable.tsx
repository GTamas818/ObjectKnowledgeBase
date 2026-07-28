import { DataGrid, type GridColDef, type GridRenderCellParams } from "@mui/x-data-grid";
import type { DocumentResponse } from "../../types/document";
import { Button, Link } from "@mui/material";
import { useNavigate } from "react-router";
import {
    Delete as DeleteIcon,
    Download as DownloadIcon,
    Preview as PreviewIcon
} from "@mui/icons-material";

interface Props {
    documents: DocumentResponse[];
    loading: boolean;
    showKnowledgeObject: boolean;
    onPreviewDocument: (document: DocumentResponse) => void;
    onDownloadDocument: (document: DocumentResponse) => void;
    onDeleteDocument?: (document: DocumentResponse) => void;
}

export default function DocumentsTable({
    documents,
    loading,
    showKnowledgeObject,
    onPreviewDocument,
    onDownloadDocument,
    onDeleteDocument
}: Props) {

    const navigate = useNavigate();
    const showKnowledgeObjectColumn = showKnowledgeObject;
    const showDeleteButton = !showKnowledgeObjectColumn && Boolean(onDeleteDocument);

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
            width: 110,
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

    return (
        <DataGrid
            rows={documents}
            columns={columns}
            loading={loading}
            autoHeight
            disableRowSelectionOnClick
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
    );
}