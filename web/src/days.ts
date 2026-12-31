// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Days without a time of day, as a data type whose Java class is java.time.LocalDate holds them. Here such a value is a Date
// at midnight where the user is. It is stored as in 2026-03-14, shown as the user's language writes a day, and edited with
// the browser's date field.
import { EDataType, type EClassifier, type EPackage } from "@emf-sapwood/core";
import { factoryOf } from "./packages.ts";
import { msg, perLocale } from "./texts.ts";

/** How a day is stored, and how a date field gives it. */
const STORED = /^(\d{4})-(\d{2})-(\d{2})$/;

/** Whether a data type's values are days: whether its Java class is `java.time.LocalDate`. */
export function isDay(type: EClassifier | null | undefined): type is EDataType {
  return type instanceof EDataType && type.instanceClassName === "java.time.LocalDate";
}

/** The day it is where the user is, or the one `later` days after it. */
export function today(later = 0): Date {
  const now = new Date();
  return new Date(now.getFullYear(), now.getMonth(), now.getDate() + later);
}

/**
 * Reads a day stored as in 2026-03-14.
 * @throws Error if the text isn't one
 */
export function parseDay(text: string): Date {
  const [, year, month, day] = (STORED.exec(text) ?? []).map(Number);
  const date = new Date(year, month - 1, day);
  date.setFullYear(year); // the constructor takes the years 0 to 99 for 1900 to 1999
  if (Number.isNaN(date.getTime()) || date.getMonth() !== month - 1 || date.getDate() !== day) {
    throw new Error(msg("days.isNotADay", text));
  }
  return date;
}

/** A day as it is stored, as in 2026-03-14. */
export function storedDay(day: Date): string {
  const digits = (value: number, count: number) => String(value).padStart(count, "0");
  return `${digits(day.getFullYear(), 4)}-${digits(day.getMonth() + 1, 2)}-${digits(day.getDate(), 2)}`;
}

const format = perLocale((locale) => new Intl.DateTimeFormat(locale, { dateStyle: "medium" }));

/** A day as the user's language writes it, as in Mar 14, 2026. */
export function dayText(day: Date): string {
  return format().format(day);
}

/** What a data type's values are converted with when the application has no conversion for it: days have one; else null. */
export function builtInConversion(type: EDataType): { createFromString(text: string): unknown; convertToString(value: unknown): string } | null {
  return isDay(type) ? { createFromString: parseDay, convertToString: (value) => storedDay(value as Date) } : null;
}

/** Gives a package's data types, and its subpackages', their built-in conversions. @internal */
export function installConversions(ePackage: EPackage): void {
  for (const type of ePackage.eClassifiers) {
    const conversion = type instanceof EDataType ? builtInConversion(type) : null;
    if (conversion !== null) {
      factoryOf(ePackage)?.setConversion(type as EDataType, conversion);
    }
  }
  for (const each of ePackage.eSubpackages) {
    installConversions(each);
  }
}

/** How often to look at the date. A timer set for midnight would be late when the computer has slept. */
const EVERY = 60_000;

/** Calls `listener` when the day has changed, at most a minute after midnight, or once the page is looked at again. Returns a function that stops. */
export function onDayChange(listener: () => void): () => void {
  let known = storedDay(new Date());
  const look = () => {
    const now = storedDay(new Date());
    if (now !== known) {
      known = now;
      listener();
    }
  };
  const timer = setInterval(look, EVERY);
  const page = typeof document === "undefined" ? null : document;
  page?.addEventListener("visibilitychange", look);
  return () => {
    clearInterval(timer);
    page?.removeEventListener("visibilitychange", look);
  };
}
