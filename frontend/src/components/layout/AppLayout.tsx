import type { ReactNode } from 'react'
import {
  AppBar,
  Toolbar,
  Typography,
  Drawer,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Box,
} from '@mui/material'

import {
  Dashboard,
  Psychology,
  Inventory2,
  Description,
} from '@mui/icons-material'

import { useNavigate, useLocation } from 'react-router-dom'

const drawerWidth = 240

type Props = {
  children: ReactNode
}

const menuItems = [
  { text: 'Dashboard', icon: <Dashboard />, path: '/' },
  { text: 'ML Models', icon: <Psychology />, path: '/ml-models' },
  { text: 'Knowledge Objects', icon: <Inventory2 />, path: '/knowledge-objects' },
  { text: 'Documents', icon: <Description />, path: '/documents' },
]

export default function AppLayout({ children }: Props) {
  const navigate = useNavigate()
  const location = useLocation()

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar
        position="fixed"
        sx={{ zIndex: (theme) => theme.zIndex.drawer + 1 }}
      >
        <Toolbar>
          <Typography variant="h6" noWrap component="div">
            Object Knowledge Base
          </Typography>
        </Toolbar>
      </AppBar>

      <Drawer
        variant="permanent"
        sx={{
          width: drawerWidth,
          flexShrink: 0,
          '& .MuiDrawer-paper': {
            width: drawerWidth,
            boxSizing: 'border-box',
          },
        }}
      >
        <Toolbar />

        <List>
          {menuItems.map((item) => (
            <ListItemButton
              key={item.text}
              selected={location.pathname === item.path}
              onClick={() => navigate(item.path)}
            >
              <ListItemIcon>{item.icon}</ListItemIcon>
              <ListItemText primary={item.text} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>

      <Box
        component="main"
        sx={{ flexGrow: 1, p: 3, bgcolor: '#f5f7fa', minHeight: '100vh' }}
      >
        <Toolbar />
        {children}
      </Box>
    </Box>
  )
}