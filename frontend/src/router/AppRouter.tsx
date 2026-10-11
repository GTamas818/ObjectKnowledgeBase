import { lazy, Suspense } from 'react'
import { Box, CircularProgress } from '@mui/material'
import { Routes, Route } from 'react-router-dom'

const DashboardPage = lazy(() => import('../pages/Dashboard/DashboardPage'))
const MlModelsPage = lazy(() => import('../pages/MlModels/MlModelsPage'))
const KnowledgeObjectsPage = lazy(() => import('../pages/KnowledgeObjects/KnowledgeObjectsPage'))
const DocumentsPage = lazy(() => import('../pages/Documents/DocumentsPage'))
const KnowledgeObjectDocumentsPage = lazy(() => import('../pages/Documents/KnowledgeObjectDocumentsPage'))
const KnowledgeObjectsByModelPage = lazy(() => import('../pages/KnowledgeObjects/KnowledgeObjectsByModelPage'))

export default function AppRouter() {
  return (
    <Suspense fallback={(
      <Box role="status" aria-label="Loading page" sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
        <CircularProgress size={24} />
      </Box>
    )}>
      <Routes>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/ml-models" element={<MlModelsPage />} />
        <Route path="/knowledge-objects" element={<KnowledgeObjectsPage />} />
        <Route path="/knowledge-objects/by-model/:modelId" element={<KnowledgeObjectsByModelPage />} />
        <Route path="/documents" element={<DocumentsPage />} />
        <Route path="/knowledge-objects/:knowledgeObjectId/documents" element={<KnowledgeObjectDocumentsPage />} />
      </Routes>
    </Suspense>
  )
}