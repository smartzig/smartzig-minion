import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import './index.css'
import App from './App.tsx'
import { ActivityList } from './pages/ActivityList'
import { ActivityView } from './pages/ActivityView'
import { ActivityForm } from './pages/ActivityForm'
import { ActivityTypeList } from './pages/ActivityTypeList'
import { RunHistory } from './pages/RunHistory'

const queryClient = new QueryClient()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<App />}>
            <Route index element={<Navigate to="/activities" replace />} />
            <Route path="activities" element={<ActivityList />} />
            <Route path="activities/new" element={<ActivityForm />} />
            <Route path="activities/:id" element={<ActivityView />} />
            <Route path="activities/:id/edit" element={<ActivityForm />} />
            <Route path="activity-types" element={<ActivityTypeList />} />
            <Route path="runs" element={<RunHistory />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
