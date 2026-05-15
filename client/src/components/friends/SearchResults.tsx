import { UserSearchResponse } from '@/types/friends';
import Image from 'next/image';

interface SearchResultsProps {
    results: UserSearchResponse[];
    onSendRequest: (userId: number) => Promise<void>;
    pendingRequests: number[];
}

export default function SearchResults({ results, onSendRequest, pendingRequests }: SearchResultsProps) {
    return (
        <ul role="list" className="divide-y divide-gray-200">
            {results.map((user) => {
                const isPending = pendingRequests.includes(user.id);

                return (
                    <li key={user.id} className="py-4">
                        <div className="flex items-center justify-between">
                            <div className="flex items-center">
                                <div className="h-10 w-10 flex-shrink-0">
                                    {user.profilePictureUrl ? (
                                        <Image
                                            className="h-10 w-10 rounded-full object-cover"
                                            src={user.profilePictureUrl}
                                            alt={`${user.firstName} ${user.lastName}`}
                                            width={40}
                                            height={40}
                                        />
                                    ) : (
                                        <div className="h-10 w-10 rounded-full bg-gray-200 flex items-center justify-center">
                      <span className="text-gray-500 font-medium text-sm">
                        {user.firstName.charAt(0)}
                          {user.lastName.charAt(0)}
                      </span>
                                        </div>
                                    )}
                                </div>
                                <div className="ml-4">
                                    <h3 className="text-sm font-medium text-gray-900">
                                        {user.firstName} {user.lastName}
                                    </h3>
                                    <p className="text-sm text-gray-500">{user.email}</p>
                                </div>
                            </div>
                            {isPending ? (
                                <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-yellow-100 text-yellow-800">
                  Request Sent
                </span>
                            ) : (
                                <button
                                    type="button"
                                    onClick={() => onSendRequest(user.id)}
                                    className="inline-flex items-center px-3 py-1.5 border border-transparent text-xs font-medium rounded-md shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                >
                                    Add Friend
                                </button>
                            )}
                        </div>
                    </li>
                );
            })}
        </ul>
    );
}