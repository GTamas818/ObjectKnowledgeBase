import { Typography } from "@mui/material";
import type { DocumentResponse } from "../../types/document";
import { useCallback, useEffect, useState } from "react";
import { downloadDocument, downloadDocuments, getDocuments } from "../../api/documentApi";
import DocumentsTable from "../../components/tables/DocumentsTable";
import AppSnackbar from "../../components/common/AppSnackbar";
import DocumentPreviewDialog from "../../components/dialogs/DocumentPreviewDialog";
import { getErrorMessage } from "../../api/errorUtils";

export default function DocumentsPage() {

    const [documents, setDocuments] =
        useState<DocumentResponse[]>([]);



    const [loading, setLoading] =
        useState(false);



    const [previewDocument, setPreviewDocument] =
        useState<DocumentResponse | null>(null)



    const [previewDialogOpen, setPreviewDialogOpen] =
        useState(false)

    
    
    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });

    //const [selectedDocumentIds, setSelectedDocumentIds] = useState<GridRowSelectionModel>({ type: "include", ids: new Set<number>() });



    const loadAllDocuments = useCallback(async () => {

        setLoading(true);

        try {

            const data = await getDocuments();

            setDocuments(data);

        } catch (error) {

            console.error(error);
        } finally {

            setLoading(false);

        }

    }, []);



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



    function handlePreview(
        document: DocumentResponse
    ) {

        setPreviewDocument(document);
        setPreviewDialogOpen(true);

    }



    useEffect(() => {
        
        let isActive = true;

        const fetchDocuments = async () => {

            try {

                const data = await getDocuments();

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

    }, [loadAllDocuments]);

    

    return (
        <>
            <Typography
                variant="h4"
                gutterBottom
            >
                Documents
            </Typography>

            <DocumentsTable
                documents={documents}
                loading={loading}
                showKnowledgeObject={true}
                onPreviewDocument={handlePreview}
                onDownloadDocument={handleDownload}
                onDeleteDocument={undefined}
                //selectedIds={selectedDocumentIds}
                //onSelectedIdsChange={setSelectedDocumentIds}
                onBulkDownloadDocuments={handleBulkDownloadDocuments}
            />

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
        </>
    );
}