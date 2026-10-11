import { lazy, Suspense, useEffect, useRef, useState, type ComponentType } from "react";
import { Box, Button, CircularProgress, Grid, Link, Paper, Typography } from "@mui/material";
import {
    Description as DescriptionIcon,
    Download as DownloadIcon,
    Inventory2 as Inventory2Icon,
    Preview as PreviewIcon,
    Psychology as PsychologyIcon
} from "@mui/icons-material";
import { useNavigate } from "react-router";
import StatisticCard from "../../components/dashboard/StatisticCard";
import type { DataGridProps, GridColDef, GridRenderCellParams } from "@mui/x-data-grid";
import type { DocumentResponse } from "../../types/document";
import { downloadDocument } from "../../api/documentApi";
import DocumentPreviewDialog from "../../components/dialogs/DocumentPreviewDialog";
import StatusCard from "../../components/dashboard/StatusCard";
import { getErrorMessage } from "../../api/errorUtils";
import AppSnackbar from "../../components/common/AppSnackbar";
import type { DashboardResponse } from "../../types/dashboard";
import { getDashboard } from "../../api/dashboardApi";

const LazyDataGrid = lazy(async () => {
    const { DataGrid } = await import("@mui/x-data-grid");
    return { default: DataGrid as ComponentType<DataGridProps<DocumentResponse>> };
});

function DeferredDataGrid({ rows, columns }: {
    rows: DocumentResponse[];
    columns: GridColDef<DocumentResponse>[];
}) {
    const containerRef = useRef<HTMLDivElement>(null);
    const [isNearViewport, setIsNearViewport] = useState(
        () => typeof IntersectionObserver === "undefined"
    );

    useEffect(() => {
        if (typeof IntersectionObserver === "undefined") {
            return;
        }

        const container = containerRef.current;
        if (!container) {
            return;
        }

        const observer = new IntersectionObserver(([entry]) => {
            if (entry?.isIntersecting) {
                setIsNearViewport(true);
                observer.disconnect();
            }
        }, { rootMargin: "300px" });

        observer.observe(container);

        return () => observer.disconnect();
    }, []);

    return (
        <Box ref={containerRef} sx={{ minHeight: 220 }}>
            {isNearViewport ? (
                <Suspense fallback={(
                    <Box role="status" aria-label="Loading recent documents" sx={{ display: "flex", justifyContent: "center", p: 4 }}>
                        <CircularProgress size={24} />
                    </Box>
                )}>
                    <LazyDataGrid
                        rows={rows}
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
                </Suspense>
            ) : null}
        </Box>
    );
}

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
                <DeferredDataGrid
                    rows={dashboard?.recentDocuments ?? []}
                    columns={columns}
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