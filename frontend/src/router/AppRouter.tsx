import { Routes, Route } from 'react-router-dom'
import DashboardPage from '../pages/Dashboard/DashboardPage'
import MlModelsPage from '../pages/MlModels/MlModelsPage'
import KnowledgeObjectsPage from '../pages/KnowledgeObjects/KnowledgeObjectsPage'
import DocumentsPage from '../pages/Documents/DocumentsPage'

export default function AppRouter() {
  return (
    <Routes>
      <Route path="/" element={<DashboardPage />} />
      <Route path="/ml-models" element={<MlModelsPage />} />
      <Route path="/knowledge-objects" element={<KnowledgeObjectsPage />} />
      <Route path="/knowledge-objects/:knowledgeObjectId/documents" element={<DocumentsPage />} />
    </Routes>
  )
}

//      <Route path="/documents" element={<DocumentsPage />} />
