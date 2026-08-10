import { useParams } from "react-router-dom";
import { Box, Typography } from "@mui/material";
import type { DocumentResponse } from "../../types/document";
import { useCallback, useEffect, useState } from "react";
import { deleteDocument, deleteDocuments, downloadDocument, downloadDocuments, getDocumentsByKnowledgeObject } from "../../api/documentApi";
import DocumentsTable from "../../components/tables/DocumentsTable";
import type { GridRowSelectionModel } from "@mui/x-data-grid";
import UploadDocumentForm from "../../components/forms/UploadDocumentForm";
import AppSnackbar from "../../components/common/AppSnackbar";
import ConfirmDeleteDialog from "../../components/dialogs/ConfirmDeleteDialog";
import DocumentPreviewDialog from "../../components/dialogs/DocumentPreviewDialog";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";
import { getKnowledgeObjects } from "../../api/knowledgeObjectApi";
import { getErrorMessage } from "../../api/errorUtils";

export default function KnowledgeObjectDocumentsPage() {

    const { knowledgeObjectId } = useParams();



    const [documents, setDocuments] =
        useState<DocumentResponse[]>([]);



    const [loading, setLoading] =
        useState(false);
    
    
    
    const [documentToDelete, setDocumentToDelete] =
        useState<DocumentResponse | null>(null)

    
    
    const [deleteDialogOpen, setDeleteDialogOpen] =
        useState(false)



    const [previewDocument, setPreviewDocument] =
        useState<DocumentResponse | null>(null)



    const [previewDialogOpen, setPreviewDialogOpen] =
        useState(false)

    
    
    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });

    const [selectedDocumentIds, setSelectedDocumentIds] = useState<GridRowSelectionModel>({ type: "include", ids: new Set<number>() });

    const [knowledgeObject, setKnowledgeObject] = useState<KnowledgeObjectResponse | null>(null);

    const loadDocuments = useCallback(async () => {

        if (!knowledgeObjectId) {
            return;
        }

        setLoading(true);

        try {

            const [data, knowledgeObjects] = await Promise.all([
                getDocumentsByKnowledgeObject(Number(knowledgeObjectId)),
                getKnowledgeObjects()
            ]);

            setDocuments(data);
            setKnowledgeObject(knowledgeObjects.find(obj => obj.id === Number(knowledgeObjectId)) || null);

        } catch (error) {

            console.error(error);

        } finally {

            setLoading(false);

        }

    }, [knowledgeObjectId]);



    async function handleDownload(
        document: DocumentResponse
    ) {
        
        try {

            await downloadDocument(
                document.id
            );

            setSnackbar({
                open: true,
                severity: "success",
                message: "Download started."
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

    async function handleBulkDownloadDocuments(documents: DocumentResponse[]) {
        if (documents.length === 0) {
            return;
        }

        try {
            await downloadDocuments(documents.map(document => document.id));

            setSnackbar({
                open: true,
                severity: "success",
                message: `Download started for ${documents.length} document${documents.length === 1 ? "" : "s"}.`
            });
        } catch (error) {
            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to download selected documents: ${getErrorMessage(error)}`
            });
        }
    }



    function handleDelete(
        document: DocumentResponse
    ) {

        setDocumentToDelete(document);
        setDeleteDialogOpen(true)

    }



    function handlePreview(
        document: DocumentResponse
    ) {

        setPreviewDocument(document);
        setPreviewDialogOpen(true);

    }



    async function confirmDelete() {
        
        if (!documentToDelete) {
            return;
        }

        try {

            await deleteDocument(
                documentToDelete.id
            );

            await loadDocuments();

            setSnackbar({
                open: true,
                severity: "success",
                message: "Document deleted successfully."
            });
            
        } catch (error) {

            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to delete document: ${getErrorMessage(error)}`
            });

        } finally {

            setDeleteDialogOpen(false);
            setDocumentToDelete(null);

        }

    }

    async function handleBulkDeleteDocuments(documents: DocumentResponse[]) {
        if (documents.length === 0) {
            return;
        }

        try {
            await deleteDocuments(documents.map(document => document.id));

            await loadDocuments();
            setSelectedDocumentIds({ type: "include", ids: new Set<number>() });

            setSnackbar({
                open: true,
                severity: "success",
                message: `${documents.length} document${documents.length === 1 ? "" : "s"} deleted successfully.`
            });
        } catch (error) {
            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to delete selected documents: ${getErrorMessage(error)}`
            });
        }
    }



    useEffect(() => {

        /*
        let isActive = true;

        const fetchDocuments = async () => {

            try {

                const data = await getDocumentsByKnowledgeObject(
                    Number(knowledgeObjectId)
                );

                if (isActive) {
                    setDocuments(data);
                }

            } catch (error) {

                console.error(error);

            }

        };

        void fetchDocuments();

        return () => {

            isActive = false;

        };
        */

        // eslint-disable-next-line react-hooks/set-state-in-effect
        void loadDocuments();
    }, [loadDocuments]);



    return (
        <>
            <Box sx={{ mb: 2 }}>
                <Typography variant="h4" gutterBottom>
                    Knowledge Object Documents
                </Typography>
                {knowledgeObject && (
                    <Typography variant="h6" color="text.secondary">
                        Showing documents for knowledge object: {knowledgeObject.displayName}
                    </Typography>
                )}
            </Box>

            <UploadDocumentForm

                knowledgeObjectId={Number(knowledgeObjectId)}

                onUploaded={loadDocuments}

                onSuccess={(uploadedCount) =>
                    setSnackbar({
                        open: true,
                        severity: "success",
                        message: `${uploadedCount} document${uploadedCount === 1 ? "" : "s"} uploaded successfully.`
                    })
                }

                onError={(uploadCount, message) =>
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: `Failed to upload ${uploadCount} document${uploadCount === 1 ? "" : "s"}: ${message}`
                    })
                }

            />

            <DocumentsTable
                documents={documents}
                loading={loading}
                showKnowledgeObject={false}
                onPreviewDocument={handlePreview}
                onDownloadDocument={handleDownload}
                onDeleteDocument={handleDelete}
                selectedIds={selectedDocumentIds}
                onSelectedIdsChange={setSelectedDocumentIds}
                onBulkDownloadDocuments={handleBulkDownloadDocuments}
                onBulkDeleteDocuments={handleBulkDeleteDocuments}
            />

            <DocumentPreviewDialog
                open={previewDialogOpen}
                document={previewDocument}
                onClose={() => {
                    setPreviewDialogOpen(false);
                    setPreviewDocument(null);
                }}
            />

            <ConfirmDeleteDialog
                open={deleteDialogOpen}
                title="Delete Document"
                message={
                    documentToDelete
                        ? `Are you sure you want to delete the document "${documentToDelete.fileName}"?`
                        : "Are you sure you want to delete this document?"
                }
                onCancel={() => {
                    setDeleteDialogOpen(false);
                    setDocumentToDelete(null);
                }}
                onConfirm={confirmDelete}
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
        </>
    );
}