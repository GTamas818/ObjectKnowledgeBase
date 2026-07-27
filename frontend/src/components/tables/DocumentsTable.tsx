import { DataGrid, type GridColDef } from "@mui/x-data-grid";
import type { DocumentResponse } from "../../types/document";
import { Button } from "@mui/material";
import {
    Delete as DeleteIcon,
    Download as DownloadIcon,
    Preview as PreviewIcon
} from "@mui/icons-material";

interface Props {
    documents: DocumentResponse[];
    loading: boolean;
    onPreviewDocument: (document: DocumentResponse) => void;
    onDownloadDocument: (document: DocumentResponse) => void;
    onDeleteDocument: (document: DocumentResponse) => void;
}

export default function DocumentsTable({
    documents,
    loading,
    onPreviewDocument,
    onDownloadDocument,
    onDeleteDocument
}: Props) {

    const columns: GridColDef<DocumentResponse>[] = [
        {
            field: "fileName",
            headerName: "File Name",
            flex: 2
        },
        {
            field: "contentType",
            headerName: "Content Type",
            flex: 1
        },
        {
            field: "fileSize",
            headerName: "Size",
            width: 120,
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
            flex: 1,
            valueFormatter: (value) =>
                new Date(value as string).toLocaleString()
        },
        {
            field: "actions",
            headerName: "Actions",
            width: 225,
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

                    <Button
                        size="small"
                        color="error"
                        variant="contained"
                        onClick={() =>
                            onDeleteDocument(params.row)
                        }
                        aria-label="Delete document"
                    >
                        <DeleteIcon />
                    </Button>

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