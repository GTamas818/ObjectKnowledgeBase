import { useEffect, useState } from "react";
import { getMlModels } from "../../api/mlModelApi";
import type { MlModelResponse } from "../../api/mlModelApi";

export default function MlModelsPage() {

    const [models, setModels] = useState<MlModelResponse[]>([]);

    useEffect(() => {
        getMlModels()
            .then(setModels)
            .catch(console.error);
    }, []);

    return (
        <div>
            <h1>ML Models</h1>

            {models.map(model => (
                <div key={model.id}>
                    {model.name} {model.version}
                </div>
            ))}
        </div>
    );
}