import { Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, Typography } from "@mui/material";
import { useEffect, useState } from "react";
import { getPreviewUrl } from "../../api/documentApi";
import type { DocumentResponse } from "../../types/document";

interface Props {
    open: boolean;
    document: DocumentResponse | null;
    onClose: () => void;
}

export default function DocumentPreviewDialog({
    open,
    document,
    onClose
}: Props) {

    const [previewText, setPreviewText] = useState("");

    useEffect(() => {
        if (!open || !document) {
            return;
        }

        const currentDocument = document;

        const isTextPreview =
            currentDocument.contentType.startsWith("text/") ||
            currentDocument.contentType === "application/json" ||
            currentDocument.contentType === "application/xml";

        if (!isTextPreview) {
            return;
        }

        let isCancelled = false;

        async function loadPreviewText() {
            try {
                const response = await fetch(getPreviewUrl(currentDocument.id));
                const text = await response.text();

                if (!isCancelled) {
                    setPreviewText(text);
                }
            } catch {
                if (!isCancelled) {
                    setPreviewText("Preview could not be loaded.");
                }
            }
        }

        void loadPreviewText();

        return () => {
            isCancelled = true;
        };
    }, [open, document]);

    if (!document) {
        return null;
    }

    const previewUrl = getPreviewUrl(document.id);
    const isPdf = document.contentType === "application/pdf";
    const isImage = document.contentType.startsWith("image/");
    const isText =
        document.contentType.startsWith("text/") ||
        document.contentType === "application/json" ||
        document.contentType === "application/xml";

    return (
        <Dialog open={open} onClose={onClose} maxWidth="lg" fullWidth>
            <DialogTitle>{document.fileName}</DialogTitle>

            <DialogContent dividers sx={{ p: 0 }}>
                {isPdf ? (
                    <Box
                        component="iframe"
                        src={previewUrl}
                        title={document.fileName}
                        sx={{ width: "100%", height: "70vh", border: "none" }}
                    />
                ) : isImage ? (
                    <Box
                        component="img"
                        src={previewUrl}
                        alt={document.fileName}
                        sx={{ display: "block", maxWidth: "100%", maxHeight: "70vh", margin: "0 auto" }}
                    />
                ) : isText ? (
                    <Box component="pre" sx={{ whiteSpace: "pre-wrap", wordBreak: "break-word", p: 2, m: 0 }}>
                        {previewText || "Loading preview..."}
                    </Box>
                ) : (
                    <Typography sx={{ p: 2 }}>
                        Preview is not available for this file type.
                    </Typography>
                )}
            </DialogContent>

            <DialogActions>
                <Button onClick={onClose}>Close</Button>
            </DialogActions>
        </Dialog>
    );
}