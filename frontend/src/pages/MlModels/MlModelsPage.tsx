import { useCallback, useEffect, useState } from "react";


import type {
    MlModelResponse
} from "../../api/mlModelApi";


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


export default function MlModelsPage() {


    const [models, setModels] =
        useState<MlModelResponse[]>([]);

    
    
    const [selectedModel, setSelectedModel] =
        useState<MlModelResponse | null>(null);

    
    
    const [dialogOpen, setDialogOpen] =
        useState(false);



    const loadModels = useCallback(async () => {

        try {

            const data = await getMlModels();

            setModels(data);

        } catch(error) {

            console.error(error);

        }

    }, []);



    function handleEdit(model: MlModelResponse) {

        setSelectedModel(model);
        setDialogOpen(true);

    }



    async function handleDelete(
        id: number
    ) {

        if(!confirm("Are you sure you want to delete this model?")) {
            return;
        }

        try {

            await deleteMlModel(id);

            await loadModels();

        } catch(error) {

            console.error(error);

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

            <CreateMlModelForm onCreated={loadModels} />

            <MlModelsTable
                models={models}
                onDelete={handleDelete}
                onEdit={handleEdit}
            />

            <EditMlModelDialog
                open={dialogOpen}
                model={selectedModel}
                onClose={() => setDialogOpen(false)}
                onUpdated={loadModels}
            />
        </>
    );

}