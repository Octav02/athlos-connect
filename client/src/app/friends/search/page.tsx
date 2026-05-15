'use client'

import { useAuth } from '@/context/AuthContext'
import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import api, { friendsApi } from '@/lib/api'
import Link from 'next/link'
import { UserSearchResponse } from '@/types/friends'
import TabNavigation from '@/components/friends/TabNavigation'
import SearchResults from '@/components/friends/SearchResults'
import { useDebounce } from '@/hooks/useDebounce'

export default function SearchFriendsPage() {
    const { user, isLoading } = useAuth()
    const router = useRouter()

    const [searchQuery, setSearchQuery] = useState('')
    const debouncedQuery = useDebounce(searchQuery, 500)
    const [searchResults, setSearchResults] = useState<UserSearchResponse[]>([])
    const [isSearching, setIsSearching] = useState(false)
    const [pendingRequests, setPendingRequests] = useState<number[]>([])
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        if (!isLoading && !user) {
            router.push('/')
        }
    }, [isLoading, user, router])

    useEffect(() => {
        if (debouncedQuery.trim().length > 0) {
            searchUsers(debouncedQuery)
        } else {
            setSearchResults([])
        }
    }, [debouncedQuery, user])

    const searchUsers = async (query: string) => {
        if (!user) return

        setIsSearching(true)
        setError(null)
        try {
            const response = await friendsApi.searchUsers(query)
            const filteredResults = response.data.filter((result: UserSearchResponse) => result.id !== user.id)
            setSearchResults(filteredResults)
        } catch (err) {
            console.error('Error searching users:', err)
            setError('Failed to search users. Please try again.')
        } finally {
            setIsSearching(false)
        }
    }

    const handleSendFriendRequest = async (userId: number) => {
        try {
            await friendsApi.sendFriendRequest(user!.id, userId)
            setPendingRequests([...pendingRequests, userId])
        } catch (err) {
            console.error('Error sending friend request:', err)
            setError('Failed to send friend request. Please try again.')
        }
    }

    if (isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow">
                <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 flex justify-between items-center">
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">Find Friends</h1>
                    <div className="flex items-center space-x-4">
                        <Link href="/dashboard" className="text-sm text-blue-600 hover:text-blue-800">
                            Back to Dashboard
                        </Link>
                    </div>
                </div>
            </header>

            {/* Main Content */}
            <main>
                <div className="mx-auto max-w-7xl py-6 sm:px-6 lg:px-8">
                    <div className="bg-white shadow sm:rounded-lg overflow-hidden">
                        <TabNavigation activeTab="search" />

                        <div className="px-4 py-5 sm:p-6">
                            {error && (
                                <div className="mb-4 bg-red-50 text-red-700 p-4 rounded-md">
                                    {error}
                                </div>
                            )}

                            <div className="mb-6">
                                <h2 className="text-xl font-medium text-gray-900 mb-4">Search for Athletes</h2>
                                <div className="flex rounded-md shadow-sm">
                                    <div className="relative flex-grow focus-within:z-10">
                                        <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none">
                                            <svg className="h-5 w-5 text-gray-400" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true">
                                                <path fillRule="evenodd" d="M8 4a4 4 0 100 8 4 4 0 000-8zM2 8a6 6 0 1110.89 3.476l4.817 4.817a1 1 0 01-1.414 1.414l-4.816-4.816A6 6 0 012 8z" clipRule="evenodd" />
                                            </svg>
                                        </div>
                                        <input
                                            type="text"
                                            name="search"
                                            id="search"
                                            className="focus:ring-blue-500 focus:border-blue-500 block w-full rounded-md pl-10 sm:text-sm border-gray-300"
                                            placeholder="Search by name or email"
                                            value={searchQuery}
                                            onChange={(e) => setSearchQuery(e.target.value)}
                                        />
                                    </div>
                                </div>
                                <p className="mt-2 text-sm text-gray-500">
                                    Search for friends by their name or email address.
                                </p>
                            </div>

                            {isSearching ? (
                                <div className="py-10 flex justify-center">
                                    <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                </div>
                            ) : searchQuery && searchResults.length > 0 ? (
                                <SearchResults
                                    results={searchResults}
                                    onSendRequest={handleSendFriendRequest}
                                    pendingRequests={pendingRequests}
                                />
                            ) : searchQuery && searchResults.length === 0 ? (
                                <div className="text-center py-12 px-4 border border-gray-200 rounded-lg">
                                    <svg
                                        className="mx-auto h-12 w-12 text-gray-400"
                                        fill="none"
                                        viewBox="0 0 24 24"
                                        stroke="currentColor"
                                        aria-hidden="true"
                                    >
                                        <path
                                            strokeLinecap="round"
                                            strokeLinejoin="round"
                                            strokeWidth={2}
                                            d="M15 12a3 3 0 11-6 0 3 3 0 016 0z"
                                        />
                                        <path
                                            strokeLinecap="round"
                                            strokeLinejoin="round"
                                            strokeWidth={2}
                                            d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z"
                                        />
                                    </svg>
                                    <h3 className="mt-2 text-sm font-medium text-gray-900">No users found</h3>
                                    <p className="mt-1 text-sm text-gray-500">
                                        We couldn't find any users matching "{searchQuery}". Try a different search term.
                                    </p>
                                </div>
                            ) : (
                                <div className="text-center py-12 px-4 border border-gray-200 rounded-lg">
                                    <svg
                                        className="mx-auto h-12 w-12 text-gray-400"
                                        fill="none"
                                        viewBox="0 0 24 24"
                                        stroke="currentColor"
                                        aria-hidden="true"
                                    >
                                        <path
                                            strokeLinecap="round"
                                            strokeLinejoin="round"
                                            strokeWidth={2}
                                            d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"
                                        />
                                    </svg>
                                    <h3 className="mt-2 text-sm font-medium text-gray-900">Search for friends</h3>
                                    <p className="mt-1 text-sm text-gray-500">
                                        Enter a name or email address to find athletes on Athlos Connect.
                                    </p>
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            </main>
        </div>
    )
}