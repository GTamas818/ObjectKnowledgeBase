import { Button, Grid, Link, Paper, Typography } from "@mui/material";
import {
    Description as DescriptionIcon,
    Download as DownloadIcon,
    Inventory2 as Inventory2Icon,
    Preview as PreviewIcon,
    Psychology as PsychologyIcon
} from "@mui/icons-material";
import { useEffect, useState } from "react";
import { useNavigate } from "react-router";
import StatisticCard from "../../components/dashboard/StatisticCard";
import { DataGrid, type GridColDef, type GridRenderCellParams } from "@mui/x-data-grid";
import type { DocumentResponse } from "../../types/document";
import { downloadDocument } from "../../api/documentApi";
import DocumentPreviewDialog from "../../components/dialogs/DocumentPreviewDialog";
import StatusCard from "../../components/dashboard/StatusCard";
import { getErrorMessage } from "../../api/errorUtils";
import AppSnackbar from "../../components/common/AppSnackbar";
import type { DashboardResponse } from "../../types/dashboard";
import { getDashboard } from "../../api/dashboardApi";

export default function DashboardPage() {
    const navigate = useNavigate();
    const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
    const [previewDocument, setPreviewDocument] = useState<DocumentResponse | null>(null);
    const [previewDialogOpen, setPreviewDialogOpen] = useState(false);

    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });

    useEffect(() => {
        getDashboard()
            .then(setDashboard)
            .catch(console.error);
    }, []);

    async function handleDownload(document: DocumentResponse) {
        try {
            await downloadDocument(document.id);

            setSnackbar({
                open: true,
                severity: "success",
                message: "Download started successfully."
            });
        } catch (error) {
            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to download document: ${getErrorMessage(error)}`
            });
        }
    }

    function handlePreview(document: DocumentResponse) {
        setPreviewDocument(document);
        setPreviewDialogOpen(true);
    }

    const columns: GridColDef<DocumentResponse>[] = [
        {
            field: "fileName",
            headerName: "File Name",
            flex: 2
        },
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
            width: 155,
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
                        onClick={() => handlePreview(params.row)}
                        aria-label="Preview document"
                    >
                        <PreviewIcon />
                    </Button>

                    <Button
                        size="small"
                        variant="contained"
                        onClick={() => handleDownload(params.row)}
                        aria-label="Download document"
                    >
                        <DownloadIcon />
                    </Button>
                </div>
            )
        }
    ];

    return (
        <Paper sx={{ p: 4 }}>
            <Typography variant="h4" gutterBottom sx={{ mb: 2 }}>
                Dashboard
            </Typography>

            <Grid container spacing={3} sx={{ mt: 1 }}>
                <Grid size={{ xs: 12, md: 4 }}>
                    <StatisticCard
                        title="ML Models"
                        value={dashboard?.mlModelCount ?? 0}
                        icon={<PsychologyIcon fontSize="large" />}
                    />
                </Grid>

                <Grid size={{ xs: 12, md: 4 }}>
                    <StatisticCard
                        title="Knowledge Objects"
                        value={dashboard?.knowledgeObjectCount ?? 0}
                        icon={<Inventory2Icon fontSize="large" />}
                    />
                </Grid>

                <Grid size={{ xs: 12, md: 4 }}>
                    <StatisticCard
                        title="Documents"
                        value={dashboard?.documentCount ?? 0}
                        icon={<DescriptionIcon fontSize="large" />}
                    />
                </Grid>
            </Grid>

            <Grid container spacing={3} sx={{ mt: 2 }}>
                <Grid size={{ xs: 12, md: 4 }}>
                    <StatusCard
                        title="Backend"
                        isOnline={dashboard?.backend}
                    />
                </Grid>

                <Grid size={{ xs: 12, md: 4 }}>
                    <StatusCard
                        title="Database"
                        isOnline={dashboard?.database}
                    />
                </Grid>

                <Grid size={{ xs: 12, md: 4 }}>
                    <StatusCard
                        title="Storage"
                        isOnline={dashboard?.storage}
                    />
                </Grid>
            </Grid>

            <Typography variant="h5" sx={{ mt: 2, mb: 2 }}>
                Recently Uploaded Documents
            </Typography>

            <Paper sx={(theme) => ({
                p: 2,
                backgroundColor: theme.palette.mode === "light"
                    ? "#eaf4ff"
                    : "#1e293b"
                })}
            >
                <DataGrid
                    rows={dashboard?.recentDocuments ?? []}
                    columns={columns}
                    autoHeight
                    disableRowSelectionOnClick
                    pageSizeOptions={[5, 10, 20]}
                    initialState={{
                        pagination: {
                            paginationModel: {
                                pageSize: 5,
                                page: 0
                            }
                        }
                    }}
                />
            </Paper>

            <DocumentPreviewDialog
                open={previewDialogOpen}
                document={previewDocument}
                onClose={() => {
                    setPreviewDialogOpen(false);
                    setPreviewDocument(null);
                }}
            />

            <AppSnackbar
                open={snackbar.open}
                message={snackbar.message}
                severity={snackbar.severity}
                onClose={() => setSnackbar(prev =>({
                    ...prev,
                    open: false
                }))}
            />
        </Paper>
    );
}