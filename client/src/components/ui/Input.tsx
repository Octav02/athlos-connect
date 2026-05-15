'use client'

import { InputHTMLAttributes, forwardRef, ForwardRefRenderFunction } from 'react'

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
    label: string
    error?: string
}

const InputBase: ForwardRefRenderFunction<HTMLInputElement, InputProps> = (
    { label, error, className = '', ...props },
    ref
) => {
    return (
        <div className="space-y-1">
            <label htmlFor={props.id} className="block text-sm font-medium text-gray-700">
                {label}
            </label>
            <input
                ref={ref}
                className={`appearance-none block w-full px-3 py-2 border ${
                    error ? 'border-red-300' : 'border-gray-300'
                } rounded-md shadow-sm placeholder-gray-400 focus:outline-none focus:ring-blue-500 focus:border-blue-500 sm:text-sm ${className}`}
                {...props}
            />
            {error && (
                <p className="text-sm text-red-600">{error}</p>
            )}
        </div>
    )
}

const Input = forwardRef<HTMLInputElement, InputProps>(InputBase)
export default Input