import { Field, Input, type InputProps } from "@chakra-ui/react";
import { forwardRef, isValidElement, type FormEvent, type ReactNode } from "react";

function findInputId(node: ReactNode): string | undefined {
  if (!node || typeof node !== "object") return undefined;
  if (isValidElement(node)) {
    const props = node.props as Record<string, unknown> | undefined;
    if (typeof props?.id === "string") return props.id;
    if (props?.children) return findInputId(props.children as ReactNode);
  }
  if (Array.isArray(node)) {
    for (const child of node) {
      const id = findInputId(child);
      if (id) return id;
    }
  }
  return undefined;
}

/**
 * Label + input + error wrapper for react-hook-form fields.
 * Replaces hand-rolled label/error markup in feature pages.
 */
export function FormField({
  label,
  error,
  helper,
  required = false,
  children,
  id,
  htmlFor,
}: {
  label: string;
  error?: string;
  helper?: string;
  required?: boolean;
  children: ReactNode;
  id?: string;
  htmlFor?: string;
}) {
  const fieldId = id ?? htmlFor ?? findInputId(children);
  return (
    <Field.Root invalid={!!error} required={required} id={fieldId} mb={4} gap="1.5">
      <Field.Label fontSize="sm" fontWeight="600" color="text.primary" htmlFor={fieldId}>
        {label}
      </Field.Label>
      {children}
      {error ? (
        <Field.ErrorText fontSize="xs" color="danger.DEFAULT">{error}</Field.ErrorText>
      ) : helper ? (
        <Field.HelperText fontSize="xs" color="text.muted">{helper}</Field.HelperText>
      ) : null}
    </Field.Root>
  );
}

/**
 * onInput handler for 10-digit mobile fields. Runs before onChange, so the form only sees the clean value.
 * Used instead of maxLength, which would cut a pasted "+91 98765 43210" down to the wrong digits.
 */
export function keepMobileDigits(e: FormEvent<HTMLInputElement>) {
  const input = e.currentTarget;
  const digits = input.value.replace(/\D/g, "").replace(/^(91|0)(?=\d{10}$)/, "").slice(0, 10);
  if (input.value !== digits) input.value = digits;
}

export const TextInput = forwardRef<HTMLInputElement, InputProps>(
  function TextInput(props, ref) {
    return (
      <Input
        ref={ref}
        w="full"
        maxW={{ base: "full", md: "24rem" }}
        bg="#FFFFFF"
        border="1px solid"
        borderColor="border.DEFAULT"
        color="text.primary"
        _placeholder={{ color: "text.muted", opacity: 1 }}
        _focus={{
          borderColor: "border.focus",
          outline: "2px solid",
          outlineColor: "border.focus",
          outlineOffset: "0px",
        }}
        _hover={{ borderColor: "border.strong" }}
        {...props}
      />
    );
  }
);
