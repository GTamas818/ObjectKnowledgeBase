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
  IconButton,
  Tooltip,
} from '@mui/material'

import {
  Dashboard,
  Psychology,
  Inventory2,
  Description,
} from '@mui/icons-material'

import { useNavigate, useLocation } from 'react-router-dom'

import LightModeIcon from "@mui/icons-material/LightMode";
import DarkModeIcon from "@mui/icons-material/DarkMode";
import { useContext } from "react";
import { ColorModeContext } from '../../theme/ColorModeContext';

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

  const { mode, toggleColorMode} =
    useContext(ColorModeContext);

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar
        position="fixed"
        sx={{ zIndex: (theme) => theme.zIndex.drawer + 1 }}
      >
        <Toolbar>
          <Typography variant="h6" noWrap component="div" sx={{ flexGrow: 1 }}>
            Object Knowledge Base
          </Typography>

          <Tooltip title={mode === "dark" ? "Switch to light mode" : "Switch to dark mode"}>
            <IconButton onClick={toggleColorMode}>
                {mode === "dark"
                    ? <LightModeIcon />
                    : <DarkModeIcon />
                }
            </IconButton>
          </Tooltip>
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
        sx={(theme) => ({
          flexGrow: 1,
          p: 3,
          bgcolor: theme.palette.mode === "light"
            ? "#f5f7fa"
            : "#121212",
          minHeight: '100vh'
        })}
      >
        <Toolbar />
        {children}
      </Box>
    </Box>
  )
}