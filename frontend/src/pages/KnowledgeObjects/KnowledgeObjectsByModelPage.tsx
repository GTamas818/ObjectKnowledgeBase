import { useCallback, useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { Box, Typography } from "@mui/material";
import { deleteKnowledgeObject, deleteKnowledgeObjects, getKnowledgeObjectsByModel, reassignKnowledgeObjects } from "../../api/knowledgeObjectApi";
import { getMlModels } from "../../api/mlModelApi";
import type { KnowledgeObjectResponse, ReassignKnowledgeObjectsRequest } from "../../types/knowledgeObject";
import type { MlModelResponse } from "../../types/mlModel";
import KnowledgeObjectsTable from "../../components/tables/KnowledgeObjectsTable";
import EditKnowledgeObjectDialog from "../../components/dialogs/EditKnowledgeObjectDialog";
import ConfirmDeleteDialog from "../../components/dialogs/ConfirmDeleteDialog";
import ReassignKnowledgeObjectsDialog from "../../components/dialogs/ReassignKnowledgeObjectsDialog";
import AppSnackbar from "../../components/common/AppSnackbar";
import type { GridRowSelectionModel } from "@mui/x-data-grid/models";
import { getErrorMessage } from "../../api/errorUtils";

export default function KnowledgeObjectsByModelPage() {
    const { modelId } = useParams();
    const [knowledgeObjects, setKnowledgeObjects] = useState<KnowledgeObjectResponse[]>([]);
    const [selectedKnowledgeObject, setSelectedKnowledgeObject] = useState<KnowledgeObjectResponse | null>(null);
    const [model, setModel] = useState<MlModelResponse | null>(null);
    const [loading, setLoading] = useState(false);
    const [dialogOpen, setDialogOpen] = useState(false);
    const [bulkEditDialogOpen, setBulkEditDialogOpen] = useState(false);
    const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
    const [knowledgeObjectToDelete, setKnowledgeObjectToDelete] = useState<KnowledgeObjectResponse | null>(null);
    const [knowledgeObjectsForBulkEdit, setKnowledgeObjectsForBulkEdit] = useState<KnowledgeObjectResponse[]>([]);
    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });

    const [selectedKnowledgeObjectIds, setSelectedKnowledgeObjectIds] = useState<GridRowSelectionModel>({ type: "include", ids: new Set<number>() });

    const loadKnowledgeObjects = useCallback(async () => {
        if (!modelId) {
            return;
        }

        setLoading(true);

        try {
            const [data, models] = await Promise.all([
                getKnowledgeObjectsByModel(Number(modelId)),
                getMlModels()
            ]);

            setKnowledgeObjects(data);

            const selectedModel = models.find(item => item.id === Number(modelId)) ?? null;
            setModel(selectedModel);
        } catch (error) {
            console.error(error);
        } finally {
            setLoading(false);
        }
    }, [modelId]);

    useEffect(() => {

        /*
        let isActive = true;
            
        const fetchKnowledgeObjects = async () => {
            
            try {
            
                const [data, models] = await Promise.all([
                    getKnowledgeObjectsByModel(Number(modelId)),
                    getMlModels()
                ]);

                const selectedModel = models.find(item => item.id === Number(modelId)) ?? null;

            
                if (isActive) {
            
                    setKnowledgeObjects(data);
                    setMlModels(models);

                    setModel(selectedModel);
            
                }
            
            } catch(error) {
            
                console.error(error);
            
            }
            
        };
            
        void fetchKnowledgeObjects();

        return () => {
                
                isActive = false;
                
            };

        }, [modelId]);
        */

        // eslint-disable-next-line react-hooks/set-state-in-effect
        void loadKnowledgeObjects();
    }, [loadKnowledgeObjects]);

    function handleEdit(knowledgeObject: KnowledgeObjectResponse) {
        setSelectedKnowledgeObject(knowledgeObject);
        setDialogOpen(true);
    }

    async function handleBulkEditKnowledgeObjects(knowledgeObjects: KnowledgeObjectResponse[]) {
        if (knowledgeObjects.length === 0) {
            return;
        }

        setKnowledgeObjectsForBulkEdit(knowledgeObjects);
        setBulkEditDialogOpen(true);
    }

    async function confirmBulkEdit(targetModel: MlModelResponse) {
        if (knowledgeObjectsForBulkEdit.length === 0) {
            return;
        }

        const request: ReassignKnowledgeObjectsRequest = {
            ids: knowledgeObjectsForBulkEdit.map(knowledgeObject => knowledgeObject.id),
            targetModelId: targetModel.id
        };

        try {
            await reassignKnowledgeObjects(request);
            await loadKnowledgeObjects();
            setSelectedKnowledgeObjectIds({ type: "include", ids: new Set<number>() });

            setSnackbar({
                open: true,
                severity: "success",
                message: `${knowledgeObjectsForBulkEdit.length} knowledge object${knowledgeObjectsForBulkEdit.length === 1 ? "" : "s"} reassigned successfully.`
            });
        } catch (error) {
            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to reassign selected knowledge objects: ${getErrorMessage(error)}`
            });
        } finally {
            setBulkEditDialogOpen(false);
            setKnowledgeObjectsForBulkEdit([]);
        }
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
                message: `Failed to delete knowledge object: ${getErrorMessage(error)}`
            });
        } finally {
            setDeleteDialogOpen(false);
            setKnowledgeObjectToDelete(null);
        }
    }

    async function handleBulkDeleteKnowledgeObjects(knowledgeObjects: KnowledgeObjectResponse[]) {
        if (knowledgeObjects.length === 0) {
            return;
        }

        try {
            await deleteKnowledgeObjects(knowledgeObjects.map(ko => ko.id));

            await loadKnowledgeObjects();

            setSelectedKnowledgeObjectIds({ type: "include", ids: new Set<number>() });

            setSnackbar({
                open: true,
                severity: "success",
                message: `${knowledgeObjects.length} knowledge object${knowledgeObjects.length === 1 ? "" : "s"} deleted successfully.`
            });
        } catch (error) {
            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to delete selected knowledge objects: ${getErrorMessage(error)}`
            });
        }
    }

    return (
        <>
            <Box sx={{ mb: 2 }}>
                <Typography variant="h4" gutterBottom>
                    Knowledge Objects by Model
                </Typography>
                {model && (
                    <Typography variant="h6" color="text.secondary">
                        Showing objects for model: {model.name} {model.version}
                    </Typography>
                )}
            </Box>

            <KnowledgeObjectsTable
                loading={loading}
                knowledgeObjects={knowledgeObjects}
                showMlModel={false}
                onDelete={handleDelete}
                onEdit={handleEdit}
                selectedIds={selectedKnowledgeObjectIds}
                onSelectedIdsChange={setSelectedKnowledgeObjectIds}
                onBulkEditKnowledgeObjects={handleBulkEditKnowledgeObjects}
                onBulkDeleteKnowledgeObjects={handleBulkDeleteKnowledgeObjects}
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
                onError={(message) =>
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: `Failed to update knowledge object: ${message}`
                    })
                }
            />

            <ReassignKnowledgeObjectsDialog
                open={bulkEditDialogOpen}
                knowledgeObjects={knowledgeObjectsForBulkEdit}
                onClose={() => setBulkEditDialogOpen(false)}
                onConfirm={confirmBulkEdit}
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
                onClose={() => setSnackbar(prev => ({ ...prev, open: false }))}
            />
        </>
    );
}