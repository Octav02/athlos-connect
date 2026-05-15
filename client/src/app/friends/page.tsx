'use client'

import { useAuth } from '@/context/AuthContext'
import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import FriendsList from '@/components/friends/FriendsList'
import api, { friendsApi } from '@/lib/api'
import Link from 'next/link'
import { FriendResponse } from '@/types/friends'
import TabNavigation from '@/components/friends/TabNavigation'

export default function FriendsPage() {
    const { user, isLoading } = useAuth()
    const router = useRouter()
    const [friends, setFriends] = useState<FriendResponse[]>([])
    const [isLoadingFriends, setIsLoadingFriends] = useState(true)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        if (!isLoading && !user) {
            router.push('/')
        }
    }, [isLoading, user, router])

    useEffect(() => {
        const token = localStorage.getItem('token')
        console.log('Token exists in localStorage:', !!token)
        if (token) {
            console.log('Token first 10 chars:', token.substring(0, 10) + '...')
        }

        console.log('API default headers:', api.defaults.headers.common)
    }, [])

    useEffect(() => {
        if (user) {
            fetchFriends()
        }
    }, [user])

    const fetchFriends = async () => {
        setIsLoadingFriends(true)
        setError(null)
        try {
            console.log('Fetching friends for user ID:', user!.id)
            console.log('Using authorization header:', api.defaults.headers.common['Authorization'])

            const response = await friendsApi.getFriends(user!.id)
            console.log('Friends API response received:', response)
            setFriends(response.data)
        } catch (err: any) {
            console.error('Error fetching friends:', err)
            if (err.response) {
                console.error('Error response:', {
                    status: err.response.status,
                    data: err.response.data,
                    headers: err.response.headers
                })
            }
            setError(`Failed to load friends. Error: ${err.message}`)
        } finally {
            setIsLoadingFriends(false)
        }
    }

    const handleRemoveFriend = async (friendId: number): Promise<void> => {
        try {
            await friendsApi.removeFriend(user!.id, friendId);
            // Update friends list after successful removal
            setFriends(prevFriends => prevFriends.filter(friend => friend.id !== friendId));

            // Clear any existing error messages
            setError(null);
        } catch (err) {
            console.error('Error removing friend:', err);
            const errorMessage = err instanceof Error ? err.message : 'Failed to remove friend. Please try again.';
            setError(errorMessage);

            // Re-throw the error so the FriendsList component can handle it appropriately
            throw err;
        }
    };

    if (isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
            <header className="bg-white shadow">
                <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 flex justify-between items-center">
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">Friends</h1>
                    <div className="flex items-center space-x-4">

                        <Link href="/dashboard" className="text-sm text-blue-600 hover:text-blue-800">
                            Back to Dashboard
                        </Link>
                    </div>
                </div>
            </header>

            <main>
                <div className="mx-auto max-w-7xl py-6 sm:px-6 lg:px-8">
                    <div className="bg-white shadow sm:rounded-lg overflow-hidden">
                        <TabNavigation activeTab="friends" />

                        <div className="px-4 py-5 sm:p-6">
                            {error && (
                                <div className="mb-4 bg-red-50 text-red-700 p-4 rounded-md">
                                    {error}
                                </div>
                            )}

                            <div className="flex justify-between items-center mb-6">
                                <h2 className="text-xl font-medium text-gray-900">Your Friends</h2>
                                <Link
                                    href="/friends/search"
                                    className="inline-flex items-center px-4 py-2 border border-transparent text-sm font-medium rounded-md shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                >
                                    Find Friends
                                </Link>
                            </div>

                            {isLoadingFriends ? (
                                <div className="py-10 flex justify-center">
                                    <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                </div>
                            ) : friends.length > 0 ? (
                                <FriendsList friends={friends} onRemoveFriend={handleRemoveFriend} />
                            ) : (
                                <div className="text-center py-12 px-4">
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
                                            d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z"
                                        />
                                    </svg>
                                    <h3 className="mt-2 text-sm font-medium text-gray-900">No friends yet</h3>
                                    <p className="mt-1 text-sm text-gray-500">Start connecting with other athletes!</p>
                                    <div className="mt-6">
                                        <Link
                                            href="/friends/search"
                                            className="inline-flex items-center px-4 py-2 border border-transparent shadow-sm text-sm font-medium rounded-md text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                        >
                                            Find Friends
                                        </Link>
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            </main>
        </div>
    )
}