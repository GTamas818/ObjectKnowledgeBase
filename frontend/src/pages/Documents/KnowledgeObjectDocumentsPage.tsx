import { useParams } from "react-router-dom";
import { Typography } from "@mui/material";
import type { DocumentResponse } from "../../types/document";
import { useCallback, useEffect, useState } from "react";
import { deleteDocument, downloadDocument, getDocumentsByKnowledgeObject } from "../../api/documentApi";
import DocumentsTable from "../../components/tables/DocumentsTable";
import UploadDocumentForm from "../../components/forms/UploadDocumentForm";
import AppSnackbar from "../../components/common/AppSnackbar";
import ConfirmDeleteDialog from "../../components/dialogs/ConfirmDeleteDialog";
import DocumentPreviewDialog from "../../components/dialogs/DocumentPreviewDialog";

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



    const loadDocuments = useCallback(async () => {

        if (!knowledgeObjectId) {
            return;
        }

        setLoading(true);

        try {

            const data =
                await getDocumentsByKnowledgeObject(
                    Number(knowledgeObjectId)
                );

            setDocuments(data);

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
                message: "Failed to download document."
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
                message: "Failed to delete document."
            });

        } finally {

            setDeleteDialogOpen(false);
            setDocumentToDelete(null);

        }

    }



    useEffect(() => {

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

    }, [knowledgeObjectId]);



    return (
        <>
            <Typography
                variant="h4"
                gutterBottom
            >
                Knowledge Object Documents
            </Typography>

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

                onError={() =>
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: "Failed to upload document."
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