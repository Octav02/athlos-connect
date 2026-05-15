'use client'

import { useState } from 'react'
import { useAuth } from '@/context/AuthContext'
import Link from 'next/link'
import Button from '@/components/ui/Button'
import Input from '@/components/ui/Input'
import Card from '@/components/ui/Card'

export default function LoginForm() {
    const { login } = useAuth()
    const [form, setForm] = useState({
        email: '',
        password: ''
    })
    const [errors, setErrors] = useState<Record<string, string>>({})
    const [isLoading, setIsLoading] = useState(false)
    const [authError, setAuthError] = useState('')

    const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const { name, value } = e.target
        setForm(prev => ({ ...prev, [name]: value }))
        if (errors[name]) {
            setErrors(prev => ({ ...prev, [name]: '' }))
        }
    }

    const validateForm = () => {
        const newErrors: Record<string, string> = {}

        if (!form.email) {
            newErrors.email = 'Email is required'
        } else if (!/\S+@\S+\.\S+/.test(form.email)) {
            newErrors.email = 'Email is invalid'
        }

        if (!form.password) {
            newErrors.password = 'Password is required'
        }

        setErrors(newErrors)
        return Object.keys(newErrors).length === 0
    }

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault()

        setAuthError('')

        if (!validateForm()) {
            return
        }

        setIsLoading(true)

        try {
            await login(form.email, form.password)
        } catch (error: any) {
            setAuthError(
                error.response?.data?.message ||
                'Unable to login. Please check your credentials and try again.'
            )
        } finally {
            setIsLoading(false)
        }
    }

    return (
        <Card className="max-w-md w-full mx-auto">
            <h1 className="text-2xl font-bold text-center text-gray-900 mb-6">
                Log in to Athlos Connect
            </h1>

            {authError && (
                <div className="bg-red-50 border border-red-200 text-red-600 px-4 py-3 rounded-md mb-4">
                    {authError}
                </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
                <Input
                    id="email"
                    name="email"
                    type="email"
                    label="Email address"
                    placeholder="you@example.com"
                    autoComplete="email"
                    required
                    value={form.email}
                    onChange={handleChange}
                    error={errors.email}
                />

                <Input
                    id="password"
                    name="password"
                    type="password"
                    label="Password"
                    placeholder="••••••••"
                    autoComplete="current-password"
                    required
                    value={form.password}
                    onChange={handleChange}
                    error={errors.password}
                />

                <div className="pt-2">
                    <Button
                        type="submit"
                        isLoading={isLoading}
                        className="w-full"
                    >
                        Sign in
                    </Button>
                </div>
            </form>

            <div className="mt-6 text-center">
                <p className="text-sm text-gray-600">
                    Don't have an account?{' '}
                    <Link
                        href="/auth/register"
                        className="text-blue-600 hover:text-blue-500 font-medium"
                    >
                        Sign up
                    </Link>
                </p>
            </div>
        </Card>
    )
}