import { useRef, useState } from "react";
import { uploadDocument } from "../../api/documentApi";
import {
    Box,
    Button,
    IconButton,
    LinearProgress,
    List,
    ListItem,
    ListItemIcon,
    ListItemText,
    Paper,
    Typography
} from "@mui/material";

import CloudUploadIcon from "@mui/icons-material/CloudUpload";
import DeleteIcon from "@mui/icons-material/Delete";
import InsertDriveFileIcon from "@mui/icons-material/InsertDriveFile";
import { getErrorMessage } from "../../api/errorUtils";

interface Props {
    knowledgeObjectId: number;
    onUploaded: () => void;
    onSuccess: (uploadedCount: number) => void;
    onError: (uploadCount: number, message: string) => void;
}

export default function UploadDocumentForm({ knowledgeObjectId, onUploaded, onSuccess, onError }: Props) {
    const [selectedFiles, setSelectedFiles] =
        useState<File[]>([]);

    const [uploading, setUploading] =
        useState(false);

    const [dragActive, setDragActive] =
        useState(false);

    const [progress, setProgress] =
        useState(0);

    const inputRef = useRef<HTMLInputElement>(null);

    const addFiles = (files: FileList | File[]) => {
        const incomingFiles = Array.from(files);

        setSelectedFiles(prev => [
            ...prev,
            ...incomingFiles
        ]);
    };

    const handleDragOver = (
        event: React.DragEvent
    ) => {
        event.preventDefault();
        setDragActive(true);
    };

    const handleDragLeave = (
        event: React.DragEvent
    ) => {
        event.preventDefault();
        setDragActive(false);
    };

    const handleDrop = (
        event: React.DragEvent
    ) => {
        event.preventDefault();
        setDragActive(false);
        addFiles(event.dataTransfer.files);
    };

    async function handleFileSelect(
        event: React.ChangeEvent<HTMLInputElement>
    ) {
        const selected =
            event.target.files;

        if (!selected) {
            return;
        }

        addFiles(selected);
        event.target.value = "";
    }

    const removeFile = (
        index: number
    ) => {
        setSelectedFiles(prev =>
            prev.filter((_, i) =>
                i !== index
            )
        );
    };

    async function handleUpload() {
        if (selectedFiles.length === 0) {
            return;
        }

        setUploading(true);
        setProgress(0);

        try {
            await uploadDocument(
                knowledgeObjectId,
                selectedFiles,
                (value) => setProgress(value)
            );

            setSelectedFiles([]);
            setProgress(100);

            onUploaded();
            onSuccess(selectedFiles.length);
        } catch (error) {
            console.error(error);
            setProgress(0);
            onError(selectedFiles.length, getErrorMessage(error));
        } finally {
            setUploading(false);
        }
    }

    return (
        <Paper sx={{ p: 2, mb: 3, display: "flex", flexDirection: "column", gap: 2 }}>
            <input
                hidden
                type="file"
                multiple
                ref={inputRef}
                onChange={handleFileSelect}
            />

            <Paper
                elevation={0}
                onDragOver={handleDragOver}
                onDragLeave={handleDragLeave}
                onDrop={handleDrop}
                onClick={() => inputRef.current?.click()}
                sx={{
                    border: "2px dashed",
                    borderColor: dragActive ? "primary.main" : "divider",
                    boxShadow: "none",
                    p: 4,
                    textAlign: "center",
                    cursor: "pointer",
                    bgcolor: dragActive ? "action.hover" : "background.paper",
                    minHeight: 180,
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    justifyContent: "center"
                }}
            >
                <CloudUploadIcon sx={{ fontSize: 60, color: "primary.main", mb: 1 }} />
                <Typography variant="h6">Drag & Drop files here</Typography>
                <Typography color="text.secondary">or click to browse</Typography>
            </Paper>

            <Paper variant="outlined" sx={{ p: 1, maxHeight: 260, overflowY: "auto" }}>
                {selectedFiles.length > 0 ? (
                    <List dense disablePadding>
                        {selectedFiles.map((file, index) => (
                            <ListItem
                                key={`${file.name}-${index}`}
                                secondaryAction={
                                    <IconButton
                                        edge="end"
                                        onClick={() => removeFile(index)}
                                        disabled={uploading}
                                    >
                                        <DeleteIcon />
                                    </IconButton>
                                }
                            >
                                <ListItemIcon>
                                    <InsertDriveFileIcon />
                                </ListItemIcon>
                                
                                <ListItemText
                                    primary={file.name}
                                    secondary={`${Math.round(file.size / 1024)} KB`}
                                />
                            </ListItem>
                        ))}
                    </List>
                ) : (
                    <Box sx={{ p: 2, textAlign: "center", color: "text.secondary" }}>
                        <Typography>No files selected yet</Typography>
                    </Box>
                )}
            </Paper>

            <Box sx={{ display: "flex", flexDirection: "column", gap: 1.5 }}>
                <LinearProgress
                    variant="determinate"
                    value={uploading ? progress : 0}
                />

                <Button
                    disabled={selectedFiles.length === 0 || uploading}
                    variant="contained"
                    onClick={handleUpload}
                    startIcon={<CloudUploadIcon />}
                >
                    {uploading ? "Uploading..." : "Upload"}
                </Button>
            </Box>
        </Paper>
    );
}