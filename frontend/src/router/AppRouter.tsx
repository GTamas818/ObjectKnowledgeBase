import { Routes, Route } from 'react-router-dom'
import DashboardPage from '../pages/Dashboard/DashboardPage'
import MlModelsPage from '../pages/MlModels/MlModelsPage'
import KnowledgeObjectsPage from '../pages/KnowledgeObjects/KnowledgeObjectsPage'
import DocumentsPage from '../pages/Documents/DocumentsPage'
import KnowledgeObjectDocumentsPage from '../pages/Documents/KnowledgeObjectDocumentsPage'
import KnowledgeObjectsByModelPage from '../pages/KnowledgeObjects/KnowledgeObjectsByModelPage'

export default function AppRouter() {
  return (
    <Routes>
      <Route path="/" element={<DashboardPage />} />
      <Route path="/ml-models" element={<MlModelsPage />} />
      <Route path="/knowledge-objects" element={<KnowledgeObjectsPage />} />
      <Route path="/knowledge-objects/by-model/:modelId" element={<KnowledgeObjectsByModelPage />} />
      <Route path="/documents" element={<DocumentsPage />} />
      <Route path="/knowledge-objects/:knowledgeObjectId/documents" element={<KnowledgeObjectDocumentsPage />} />
    </Routes>
  )
}