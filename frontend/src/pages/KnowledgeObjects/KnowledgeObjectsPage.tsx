import { useState, useCallback, useEffect } from "react";
import { deleteKnowledgeObject, getKnowledgeObjects } from "../../api/knowledgeObjectApi";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";

import {
    Typography
} from "@mui/material";
import KnowledgeObjectsTable from "../../components/tables/KnowledgeObjectsTable";
import CreateKnowledgeObjectForm from "../../components/forms/CreateKnowledgeObjectForm";
import AppSnackbar from "../../components/common/AppSnackbar";
import EditKnowledgeObjectDialog from "../../components/dialogs/EditKnowledgeObjectDialog";
import ConfirmDeleteDialog from "../../components/dialogs/ConfirmDeleteDialog";



export default function KnowledgeObjectsPage() {
    
    const [knowledgeObjects, setKnowledgeObjects] =
        useState<KnowledgeObjectResponse[]>([]);


    
    const [selectedKnowledgeObject, setSelectedKnowledgeObject] =
        useState<KnowledgeObjectResponse | null>(null);
    
        
        
    const [dialogOpen, setDialogOpen] =
        useState(false);



    const [loading, setLoading] =
        useState(false);



    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });



    const [deleteDialogOpen, setDeleteDialogOpen] =
        useState(false);



    const [knowledgeObjectToDelete, setKnowledgeObjectToDelete] =
        useState<KnowledgeObjectResponse | null>(null);



    const loadKnowledgeObjects = useCallback(async () => {

        setLoading(true);

        try {

            const data = await getKnowledgeObjects();

            setKnowledgeObjects(data);

        } catch (error) {

            console.error(error);

        } finally {

            setLoading(false);

        }

    }, []);



    function handleEdit(knowledgeObject: KnowledgeObjectResponse) {

        setSelectedKnowledgeObject(knowledgeObject);
        setDialogOpen(true);

    }



    function handleDelete(knowledgeObject: KnowledgeObjectResponse) {

        setKnowledgeObjectToDelete(knowledgeObject);
        setDeleteDialogOpen(true);

    }



    async function confirmDelete() {

        if (!knowledgeObjectToDelete) return;

        try {

            await deleteKnowledgeObject(knowledgeObjectToDelete.id);

            await loadKnowledgeObjects();

            setSnackbar({
                open: true,
                severity: "success",
                message: "Knowledge object deleted successfully."
            });

        } catch (error) {

            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: "Failed to delete knowledge object."
            });

        } finally {

            setDeleteDialogOpen(false);
            setKnowledgeObjectToDelete(null);

        }

    }



    useEffect(() => {
    
        let isActive = true;
    
        const fetchKnowledgeObjects = async () => {
    
            try {
    
                const data = await getKnowledgeObjects();
    
                if (isActive) {
    
                    setKnowledgeObjects(data);
    
                }
    
            } catch(error) {
    
                console.error(error);
    
            }
    
        };
    
        void fetchKnowledgeObjects();
    
        return () => {
    
            isActive = false;
    
        };
    
    }, []);



    return (
        <>
            <Typography variant="h4" gutterBottom>
                Knowledge Objects
            </Typography>
            
            <CreateKnowledgeObjectForm
                onCreated={loadKnowledgeObjects}
                onSuccess={() =>
                    setSnackbar({
                        open: true,
                        severity: "success",
                        message: "Knowledge object created successfully."
                    })
                }
                onError={() =>
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: "Failed to create knowledge object."
                    })
                }
            />

            <KnowledgeObjectsTable
                loading={loading}
                knowledgeObjects={knowledgeObjects}
                onDelete={handleDelete}
                onEdit={handleEdit}
            />

            <EditKnowledgeObjectDialog
                open={dialogOpen}
                model={selectedKnowledgeObject}
                onClose={() => setDialogOpen(false)}
                onUpdated={loadKnowledgeObjects}
                onSuccess={() =>
                    setSnackbar({
                        open: true,
                        severity: "success",
                        message: "Knowledge object updated successfully."
                    })
                }
                onError={() =>
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: "Failed to update knowledge object."
                    })
                }
            />

            <ConfirmDeleteDialog
                open={deleteDialogOpen}
                title="Delete Knowledge Object"
                message={
                    knowledgeObjectToDelete
                        ? `Are you sure you want to delete the knowledge object "${knowledgeObjectToDelete.displayName}"?`
                        : "Are you sure you want to delete this knowledge object?"
                }
                onCancel={() => {
                    setDeleteDialogOpen(false);
                    setKnowledgeObjectToDelete(null);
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