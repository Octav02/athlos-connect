'use client'

import { createContext, useContext, useState, useEffect, ReactNode } from 'react'
import { useRouter, usePathname } from 'next/navigation'
import api from '@/lib/api'
import { createLogger } from '@/lib/logger';

type User = {
    id: number
    email: string
    firstName: string
    lastName: string
    profilePictureUrl?: string
}

type AuthContextType = {
    user: User | null
    isLoading: boolean
    isAuthenticated: boolean
    login: (email: string, password: string) => Promise<void>
    register: (data: RegisterFormData) => Promise<void>
    logout: () => void
}

type RegisterFormData = {
    email: string
    password: string
    firstName: string
    lastName: string
}

const AuthContext = createContext<AuthContextType | undefined>(undefined)
const logger = createLogger('AuthContext');

export function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<User | null>(null)
    const [isLoading, setIsLoading] = useState(true)
    const router = useRouter()
    const pathname = usePathname()

    useEffect(() => {
        const initAuth = async () => {
            const token = localStorage.getItem('token')

            if (token) {
                try {
                    api.defaults.headers.common['Authorization'] = `Bearer ${token}`

                    const userData = localStorage.getItem('user')
                    if (userData) {
                        setUser(JSON.parse(userData))
                    }
                } catch (error) {
                    console.error('Auth initialization error:', error)
                    localStorage.removeItem('token')
                    localStorage.removeItem('user')
                }
            }

            setIsLoading(false)
        }

        initAuth()
    }, [])

    useEffect(() => {
        if (isLoading) return

        const publicRoutes = ['/', '/auth/login', '/auth/register']
        const isPublicRoute = publicRoutes.includes(pathname)

        if (user) {
            if (isPublicRoute) {
                router.push('/dashboard')
            }
        } else {
            if (!isPublicRoute) {
                router.push('/')
            }
        }
    }, [isLoading, user, pathname, router])

    const login = async (email: string, password: string) => {
        logger.info('Login attempt for ', { email })
        try {
            const response = await api.post('/api/users/login', { email, password })
            logger.info('Login successful', { userId: response.data.user.id });
            const { token, user } = response.data

            localStorage.setItem('token', token)
            localStorage.setItem('user', JSON.stringify(user))

            api.defaults.headers.common['Authorization'] = `Bearer ${token}`

            setUser(user)

            router.push('/dashboard')
        } catch (error) {
            logger.error('Login failed', error);
            throw error
        }
    }

    const register = async (data: RegisterFormData) => {
        try {
            logger.info('Register attempt')
            await api.post('/api/users/register', data)

            logger.info('Registration successful, logging in')
            await login(data.email, data.password)
        } catch (error) {
            logger.error('Registration failed', error);
            throw error
        }
    }

    const logout = () => {
        logger.info('Logout attempt')
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        delete api.defaults.headers.common['Authorization']

        setUser(null)

        router.push('/')
    }

    return (
        <AuthContext.Provider
            value={{
                user,
                isLoading,
                isAuthenticated: !!user,
                login,
                register,
                logout,
            }}
        >
            {children}
        </AuthContext.Provider>
    )
}

export function useAuth() {
    const context = useContext(AuthContext)
    if (context === undefined) {
        throw new Error('useAuth must be used within an AuthProvider')
    }
    return context
}