/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member A - platform, persistence, reports and application shell
 *
 * TODO(A): implement this file.
 * - implements Repository<T> over an in-memory LinkedHashMap loaded at start-up
 * - save() writes through Serializer + StorageAdapter on every change
 * - delete() removes the entity and rewrites the file
 * - load() is all-or-nothing: a bad row becomes DataCorruptionException with line number
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
