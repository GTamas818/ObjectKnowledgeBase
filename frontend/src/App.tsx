import { ThemeProvider, CssBaseline } from '@mui/material'
import { BrowserRouter } from 'react-router-dom'
import { createAppTheme } from './theme/theme'
import AppLayout from './components/layout/AppLayout'
import AppRouter from './router/AppRouter'
import { useMemo, useState } from 'react'
import { ColorModeContext } from './theme/ColorModeContext'

function App() {

  const [mode, setMode] =
    useState<"light" | "dark">(() => {

      const savedMode = localStorage.getItem("theme");

      return savedMode === "dark"
          ? "dark"
          : "light";

    });

  const theme = useMemo(() => createAppTheme(mode), [mode]);
  
  const colorMode =
    useMemo(
        () => ({
            toggleColorMode: () => {
                setMode((previous) => {

                    const next = previous === "light"
                        ? "dark"
                        : "light";

                    localStorage.setItem(
                      "theme",
                      next
                    );

                    return next;

                }
                    
                );
            },
        }),
        []
    );

  return (
    <ColorModeContext.Provider value={{ mode, toggleColorMode: colorMode.toggleColorMode }}>
      <ThemeProvider theme={theme}>
        <CssBaseline />

        <BrowserRouter>
          <AppLayout>
            <AppRouter />
          </AppLayout>
        </BrowserRouter>
      </ThemeProvider>
    </ColorModeContext.Provider>
  )
}

export default App