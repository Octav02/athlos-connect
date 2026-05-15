'use client'

import { useState } from 'react'
import { useAuth } from '@/context/AuthContext'
import Link from 'next/link'
import Button from '@/components/ui/Button'
import Input from '@/components/ui/Input'
import Card from '@/components/ui/Card'

export default function RegisterForm() {
    const { register } = useAuth()
    const [form, setForm] = useState({
        firstName: '',
        lastName: '',
        email: '',
        password: '',
        confirmPassword: ''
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

        if (!form.firstName) {
            newErrors.firstName = 'First name is required'
        }

        if (!form.lastName) {
            newErrors.lastName = 'Last name is required'
        }

        if (!form.email) {
            newErrors.email = 'Email is required'
        } else if (!/\S+@\S+\.\S+/.test(form.email)) {
            newErrors.email = 'Email is invalid'
        }

        if (!form.password) {
            newErrors.password = 'Password is required'
        } else if (form.password.length < 8) {
            newErrors.password = 'Password must be at least 8 characters'
        }

        if (form.password !== form.confirmPassword) {
            newErrors.confirmPassword = 'Passwords do not match'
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
            await register({
                firstName: form.firstName,
                lastName: form.lastName,
                email: form.email,
                password: form.password
            })
        } catch (error: any) {
            setAuthError(
                error.response?.data?.message ||
                'Registration failed. Please try again.'
            )
        } finally {
            setIsLoading(false)
        }
    }

    return (
        <Card className="max-w-md w-full mx-auto">
            <h1 className="text-2xl font-bold text-center text-gray-900 mb-6">
                Create your account
            </h1>

            {authError && (
                <div className="bg-red-50 border border-red-200 text-red-600 px-4 py-3 rounded-md mb-4">
                    {authError}
                </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <Input
                        id="firstName"
                        name="firstName"
                        type="text"
                        label="First name"
                        autoComplete="given-name"
                        required
                        value={form.firstName}
                        onChange={handleChange}
                        error={errors.firstName}
                    />

                    <Input
                        id="lastName"
                        name="lastName"
                        type="text"
                        label="Last name"
                        autoComplete="family-name"
                        required
                        value={form.lastName}
                        onChange={handleChange}
                        error={errors.lastName}
                    />
                </div>

                <Input
                    id="email"
                    name="email"
                    type="email"
                    label="Email address"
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
                    autoComplete="new-password"
                    required
                    value={form.password}
                    onChange={handleChange}
                    error={errors.password}
                />

                <Input
                    id="confirmPassword"
                    name="confirmPassword"
                    type="password"
                    label="Confirm password"
                    autoComplete="new-password"
                    required
                    value={form.confirmPassword}
                    onChange={handleChange}
                    error={errors.confirmPassword}
                />

                <div className="pt-2">
                    <Button
                        type="submit"
                        isLoading={isLoading}
                        className="w-full"
                    >
                        Create account
                    </Button>
                </div>
            </form>

            <div className="mt-6 text-center">
                <p className="text-sm text-gray-600">
                    Already have an account?{' '}
                    <Link
                        href="/auth/login"
                        className="text-blue-600 hover:text-blue-500 font-medium"
                    >
                        Sign in
                    </Link>
                </p>
            </div>
        </Card>
    )
}