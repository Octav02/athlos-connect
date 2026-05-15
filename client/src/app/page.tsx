'use client'

import Link from 'next/link'
import { useAuth } from '@/context/AuthContext'
import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { createLogger } from '@/lib/logger'

const logger = createLogger('Home')

export default function Home() {
  const { isAuthenticated, isLoading } = useAuth()
  const router = useRouter()

  useEffect(() => {
    logger.info('Home page rendered with auth state:', { isAuthenticated, isLoading })

    if (isAuthenticated && !isLoading) {
      logger.info('User authenticated, redirecting to dashboard')
      router.push('/dashboard')
    }
  }, [isAuthenticated, isLoading, router])

  if (isLoading) {
    logger.debug('Showing loading state')
    return (
        <div className="flex min-h-screen flex-col items-center justify-center">
          <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
        </div>
    )
  }

  logger.debug('Rendering home page for unauthenticated user')
  return (
      <main className="flex min-h-screen flex-col items-center justify-center p-6 bg-gradient-to-b from-blue-50 to-indigo-100">
        <div className="text-center max-w-3xl mx-auto">
          <h1 className="text-5xl font-bold text-blue-700 mb-6">
            Athlos Connect
          </h1>

          <p className="text-xl text-gray-700 mb-8">
            Join events, connect with other athletes, and track your sports activities
          </p>

          <div className="flex flex-col sm:flex-row gap-4 justify-center">
            <Link
                href="/auth/login"
                className="px-6 py-3 bg-blue-600 text-white rounded-md font-medium hover:bg-blue-700 transition-colors"
            >
              Sign in
            </Link>

            <Link
                href="/auth/register"
                className="px-6 py-3 bg-white text-blue-600 rounded-md font-medium hover:bg-gray-50 border border-blue-200 transition-colors"
            >
              Create account
            </Link>
          </div>
        </div>
      </main>
  )
}