import { useCallback, useEffect, useState } from "react";


import type {
    MlModelResponse
} from "../../types/mlModel";


import {
    getMlModels
} from "../../api/mlModelApi";


import CreateMlModelForm from "../../components/forms/CreateMlModelForm";


import {
    Typography
} from "@mui/material";


import {
    deleteMlModel
} from "../../api/mlModelApi";


import MlModelsTable from "../../components/tables/MlModelsTable";


import EditMlModelDialog from "../../components/dialogs/EditMlModelDialog";


import AppSnackbar from "../../components/common/AppSnackbar";


import ConfirmDeleteDialog from "../../components/dialogs/ConfirmDeleteDialog";
import { getErrorMessage } from "../../api/errorUtils";


export default function MlModelsPage() {


    const [models, setModels] =
        useState<MlModelResponse[]>([]);

    
    
    const [selectedModel, setSelectedModel] =
        useState<MlModelResponse | null>(null);

    
    
    const [dialogOpen, setDialogOpen] =
        useState(false);


    
    const [loading, setLoading] =
        useState(false);



    const [snackbar, setSnackbar] = useState({
        open: false,
        message: "",
        severity: "success" as "success" | "error" | "warning" | "info"
    });



    const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);



    const [modelToDelete, setModelToDelete] =
        useState<MlModelResponse | null>(null);



    const loadModels = useCallback(async () => {

        setLoading(true);

        try {

            const data = await getMlModels();

            setModels(data);

        } catch(error) {

            console.error(error);

        } finally {

            setLoading(false);

        }

    }, []);



    function handleEdit(model: MlModelResponse) {

        setSelectedModel(model);
        setDialogOpen(true);

    }



    async function handleDelete(
        model: MlModelResponse
    ) {

        setModelToDelete(model);

        setDeleteDialogOpen(true);
    }



    async function confirmDelete() {

        if (!modelToDelete) return;

        try {

            await deleteMlModel(modelToDelete.id);

            await loadModels();

            setSnackbar({
                open: true,
                severity: "success",
                message: "ML model deleted successfully."
            });

        } catch(error) {

            console.error(error);

            setSnackbar({
                open: true,
                severity: "error",
                message: `Failed to delete ML model: ${getErrorMessage(error)}`
            });

        } finally {

            setDeleteDialogOpen(false);
            setModelToDelete(null);

        }

    }



    useEffect(() => {

        let isActive = true;

        const fetchModels = async () => {

            try {

                const data = await getMlModels();

                if (isActive) {

                    setModels(data);

                }

            } catch(error) {

                console.error(error);

            }

        };

        void fetchModels();

        return () => {

            isActive = false;

        };

    }, []);



    return (
        <>
            <Typography variant="h4" gutterBottom>
                ML Models
            </Typography>

            <CreateMlModelForm
                onCreated={loadModels}
                onSuccess={() => {
                    setSnackbar({
                        open: true,
                        severity: "success",
                        message: "ML model created successfully."
                    });
                }}
                onError={(message) => {
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: `Failed to create ML model: ${message}`
                    });
                }}
            />

            <MlModelsTable
                loading={loading}
                models={models}
                onDelete={handleDelete}
                onEdit={handleEdit}
            />

            <EditMlModelDialog
                open={dialogOpen}
                model={selectedModel}
                onClose={() => setDialogOpen(false)}
                onUpdated={loadModels}
                onSuccess={() => {
                    setSnackbar({
                        open: true,
                        severity: "success",
                        message: "ML model updated successfully."
                    });
                }}
                onError={(message) => {
                    setSnackbar({
                        open: true,
                        severity: "error",
                        message: `Failed to update ML model: ${message}`
                    });
                }}
            />

            <ConfirmDeleteDialog
                open={deleteDialogOpen}
                title="Delete ML Model"
                message={
                    modelToDelete
                        ? `Are you sure you want to delete the model "${modelToDelete.name}"?`
                        : "Are you sure you want to delete this model?"
                }
                onCancel={() => {
                    setDeleteDialogOpen(false);
                    setModelToDelete(null);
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